package com.davidparry.factory.observability;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.testsupport.MutableClock;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The index of works waiting for answers: kept by each pass, written at the head it read and
 * tried again when another writer moved it, never in the way of the run, and read by a gauge
 * through a cache that this process's own writes refresh.
 */
@ExtendWith(OutputCaptureExtension.class)
class PendingEvaluationsTest {

    private static final WorkId BILLING = new WorkId("REQ-1");

    private static final WorkId LEDGER = new WorkId("REQ-2");

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-04T09:00:00Z"));

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(this.clock);

    private final PendingEvaluations pending = new PendingEvaluations(this.memory, this.clock);

    @Test
    void aWorkIsPendingWhileItsRunWaitsForAnswersAndNotOnceItMovesOn() {
        pass(this.pending, BILLING, RunStatus.WAITING, RunState.AWAITING_ANSWERS);
        pass(this.pending, BILLING, RunStatus.WAITING, RunState.AWAITING_ANSWERS);
        pass(this.pending, LEDGER, RunStatus.WAITING, RunState.AWAITING_ANSWERS);
        assertThat(this.pending.count()).as("one entry per work, however many passes find it waiting").isEqualTo(2);

        pass(this.pending, BILLING, RunStatus.COMPLETED, null);
        assertThat(this.pending.count()).isEqualTo(1);
        assertThat(this.memory.visible(PendingEvaluations.WORK, MemoryId.PENDING_EVALUATION))
                .extracting(MemoryEntry::payload).containsExactly("REQ-2");
        assertThat(this.memory.history(PendingEvaluations.WORK))
                .allMatch(entry -> entry.producer().equals(PendingEvaluations.PRODUCER))
                .filteredOn(MemoryEntry::hidden).extracting(MemoryEntry::payload).containsExactly("REQ-1");

        pass(this.pending, LEDGER, RunStatus.WAITING, "awaiting-review");
        assertThat(this.pending.count()).as("a run waiting for a person's review is not").isZero();
    }

    @Test
    void aPassThatLeavesAWorkNotPendingWritesNothing() {
        pass(this.pending, BILLING, RunStatus.COMPLETED, null);

        assertThat(this.memory.head(PendingEvaluations.WORK)).isZero();
        assertThat(this.pending.count()).isZero();
    }

    @Test
    void theGaugeReadsTheIndexThroughACacheThatItsOwnWritesRefresh() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        this.pending.bindTo(registry);
        Gauge gauge = registry.get(AppMeters.REQUIREMENTS_PENDING_EVALUATION).gauge();
        assertThat(gauge.value()).isZero();

        this.memory.append(PendingEvaluations.WORK, 0, Producer.source("another-replica"),
                List.of(new NewEntry(MemoryId.PENDING_EVALUATION, "String", "REQ-9")));
        this.clock.advance(PendingEvaluations.CACHE.minusMillis(1));
        assertThat(gauge.value()).as("another process's write waits for the cache").isZero();
        this.clock.advance(Duration.ofMillis(1));
        assertThat(gauge.value()).isEqualTo(1);

        pass(this.pending, BILLING, RunStatus.WAITING, RunState.AWAITING_ANSWERS);
        assertThat(gauge.value()).as("this process's write does not").isEqualTo(2);
    }

    @Test
    void aWriteThatMeetsAnotherIsTriedAgainAtTheNewHead() {
        InMemoryMemoryStore racing = new InMemoryMemoryStore(this.clock) {
            private boolean raced;

            @Override
            public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer,
                    List<NewEntry> entries) {
                if (!this.raced) {
                    this.raced = true;
                    super.append(work, expectedHead, Producer.source("another-replica"),
                            List.of(new NewEntry(MemoryId.PENDING_EVALUATION, "String", "REQ-9")));
                }
                return super.append(work, expectedHead, producer, entries);
            }
        };
        PendingEvaluations index = new PendingEvaluations(racing, this.clock);

        pass(index, BILLING, RunStatus.WAITING, RunState.AWAITING_ANSWERS);

        assertThat(racing.visible(PendingEvaluations.WORK, MemoryId.PENDING_EVALUATION))
                .extracting(MemoryEntry::payload).containsExactly("REQ-9", "REQ-1");
        assertThat(index.count()).isEqualTo(2);
    }

    @Test
    void anIndexThatKeepsMovingIsGivenUpOnAndTheRunGoesOn(CapturedOutput output) {
        AtomicInteger tries = new AtomicInteger();
        InMemoryMemoryStore busy = new InMemoryMemoryStore(this.clock) {
            @Override
            public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer,
                    List<NewEntry> entries) {
                tries.incrementAndGet();
                throw new MemoryConflictException(work, expectedHead, expectedHead + 1);
            }
        };

        pass(new PendingEvaluations(busy, this.clock), BILLING, RunStatus.WAITING, RunState.AWAITING_ANSWERS);

        assertThat(tries).hasValue(PendingEvaluations.TRIES);
        assertThat(output).contains("The pending-evaluation index was not updated for REQ-1");
    }

    @Test
    void aStoreThatFailsIsLoggedAndTheRunGoesOn(CapturedOutput output) {
        InMemoryMemoryStore down = new InMemoryMemoryStore(this.clock) {
            @Override
            public long head(WorkId work) {
                throw new IllegalStateException("the store is down");
            }
        };

        pass(new PendingEvaluations(down, this.clock), LEDGER, RunStatus.COMPLETED, null);

        assertThat(output).contains("not updated for REQ-2").contains("the store is down");
    }

    /** Runs a pass that ends with {@code status}, and checks the index hands back its result. */
    private void pass(PendingEvaluations index, WorkId work, RunStatus status, String reason) {
        RunResult result = new RunResult(new RunState(status, reason, null, List.of(), this.clock.millis(),
                this.clock.millis(), 0, 1), 1);

        assertThat(index.observeRun(work, () -> result)).isSameAs(result);
    }
}
