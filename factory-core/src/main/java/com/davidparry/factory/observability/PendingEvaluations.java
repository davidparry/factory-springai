package com.davidparry.factory.observability;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.domain.run.RunResult;

/**
 * The works whose runs wait for answers before their requirements are evaluated again, which the
 * {@link AppMeters#REQUIREMENTS_PENDING_EVALUATION} gauge counts. {@link MemoryStore} cannot list
 * works, so the index is a board of its own, {@link #WORK}: one {@link MemoryId#PENDING_EVALUATION}
 * entry per waiting work, added when a pass leaves its run waiting for answers and hidden when a
 * later pass leaves it any other way. Each write passes the head it read and is tried again on a
 * {@link MemoryConflictException}, so processes that share a store keep one index.
 *
 * <p>The gauge reads the index through a cache of {@link #CACHE}, which this process's own writes
 * refresh. A failed update is logged, never thrown: the pass has already recorded the run.
 */
public final class PendingEvaluations implements RunObserver, MeterBinder {

    /** The work the index is kept on. */
    public static final WorkId WORK = new WorkId("factory-pending-evaluation");

    static final Producer PRODUCER = Producer.source("pending-evaluation");

    static final Duration CACHE = Duration.ofSeconds(10);

    static final int TRIES = 5;

    private static final Logger log = LoggerFactory.getLogger(PendingEvaluations.class);

    private final MemoryStore memory;

    private final Clock clock;

    private volatile Count cached;

    public PendingEvaluations(MemoryStore memory, Clock clock) {
        this.memory = Objects.requireNonNull(memory, "memory");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public RunResult observeRun(WorkId work, Supplier<RunResult> pass) {
        RunResult result = pass.get();
        try {
            update(work, result.state().awaitingAnswers());
        }
        catch (RuntimeException ex) {
            log.warn("The pending-evaluation index was not updated for {} ({})", work.value(), ex.toString());
        }
        return result;
    }

    @Override
    public void bindTo(MeterRegistry registry) {
        Gauge.builder(AppMeters.REQUIREMENTS_PENDING_EVALUATION, this, PendingEvaluations::count)
                .description("Works whose runs wait for answers before their requirements are evaluated again")
                .strongReference(true)
                .register(registry);
    }

    /** How many works wait for answers, as the index stood at most {@link #CACHE} ago. */
    public int count() {
        Count seen = this.cached;
        if (seen == null || this.clock.millis() - seen.readAt() >= CACHE.toMillis()) {
            seen = remember(this.memory.visible(WORK, MemoryId.PENDING_EVALUATION).size());
        }
        return seen.works();
    }

    private void update(WorkId work, boolean waiting) {
        MemoryConflictException last = null;
        for (int tries = 0; tries < TRIES; tries++) {
            long head = this.memory.head(WORK);
            List<MemoryEntry> pending = this.memory.visible(WORK, MemoryId.PENDING_EVALUATION);
            Optional<MemoryEntry> entry = pending.stream()
                    .filter(candidate -> candidate.payload().equals(work.value()))
                    .findFirst();
            try {
                if (waiting && entry.isEmpty()) {
                    this.memory.append(WORK, head, PRODUCER,
                            List.of(new NewEntry(MemoryId.PENDING_EVALUATION, "String", work.value())));
                    remember(pending.size() + 1);
                }
                else if (!waiting && entry.isPresent()) {
                    this.memory.hide(WORK, head, entry.get().sequence());
                    remember(pending.size() - 1);
                }
                else {
                    remember(pending.size());
                }
                return;
            }
            catch (MemoryConflictException conflict) {
                last = conflict;
            }
        }
        throw last;
    }

    private Count remember(int works) {
        Count count = new Count(works, this.clock.millis());
        this.cached = count;
        return count;
    }

    private record Count(int works, long readAt) {
    }
}
