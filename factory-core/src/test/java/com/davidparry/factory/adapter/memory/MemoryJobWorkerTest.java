package com.davidparry.factory.adapter.memory;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.BoardMemoryJobs;
import com.davidparry.factory.domain.run.MemoryJobDone;
import com.davidparry.factory.domain.run.PassLocks;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunMemory;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class MemoryJobWorkerTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-16T12:00:00Z"), ZoneOffset.UTC);

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(this.clock);

    private final MemoryCodec codec = JsonFixtures.codec();

    private final BoardMemoryJobs jobs = new BoardMemoryJobs(this.memory, this.codec, this.clock);

    private final List<String> heard = new CopyOnWriteArrayList<>();

    private final RunMemory recording = new RunMemory() {
        @Override
        public void finished(RunBoard board, List<ContextId> contexts, RunStatus status) {
            MemoryJobWorkerTest.this.heard.add(board.work().value() + " " + status.code() + " " + contexts);
        }
    };

    private final PassLocks locks = new PassLocks() {
        @Override
        public <T> T withLock(WorkId work, Supplier<T> pass) {
            MemoryJobWorkerTest.this.heard.add("turn " + work.value());
            return pass.get();
        }
    };

    @Test
    void eachJobIsDoneInItsWorksTurnThroughFinishedThenMarkedDoneAndItsIndexEntryCleared() {
        end(WORK, RunStatus.FAILED);
        MemoryJobWorker worker = worker(this.recording);

        assertThat(worker.drain()).isEqualTo(1);

        assertThat(this.heard).containsExactly("turn REQ-1", "REQ-1 failed [product:billing]");
        assertThat(this.jobs.pending(WORK)).isEmpty();
        assertThat(this.jobs.indexed()).isEmpty();
        assertThat(marks(WORK)).extracting(MemoryJobDone::succeeded).containsExactly(true);
        assertThat(worker.drain()).as("a done job is not done again").isZero();
    }

    @Test
    void anIndexEntryWhoseEndWasNeverWrittenIsClearedWithoutAJob() {
        this.memory.append(BoardMemoryJobs.WORK, 0, Producer.source("memory-jobs"),
                List.of(new NewEntry(MemoryId.MEMORY_JOBS, "String", WORK.value())));

        assertThat(worker(this.recording).drain()).isZero();

        assertThat(this.jobs.indexed()).isEmpty();
        assertThat(this.heard).containsExactly("turn REQ-1");
    }

    @Test
    void aJobThatFailsStaysForTheNextDrainAndTheJobsAfterItAreStillDone(CapturedOutput output) {
        end(WORK, RunStatus.ESCALATED);
        end(new WorkId("REQ-2"), RunStatus.COMPLETED);
        AtomicInteger failures = new AtomicInteger(1);
        MemoryJobWorker worker = worker(new RunMemory() {
            @Override
            public void finished(RunBoard board, List<ContextId> contexts, RunStatus status) {
                if (board.work().equals(WORK) && failures.getAndDecrement() > 0) {
                    throw new IllegalStateException("store down");
                }
                MemoryJobWorkerTest.this.heard.add(board.work().value() + " " + status.code());
            }
        });

        assertThat(worker.drain()).isEqualTo(1);
        assertThat(this.heard).containsExactly("turn REQ-1", "turn REQ-2", "REQ-2 completed");
        assertThat(this.jobs.indexed()).extracting(BoardMemoryJobs.Indexed::work).containsExactly(WORK);
        assertThat(output).contains("The memory jobs of REQ-1 were not done (java.lang.IllegalStateException: store down)");

        assertThat(worker.drain()).isEqualTo(1);
        assertThat(this.heard).endsWith("REQ-1 escalated");
        assertThat(marks(WORK)).extracting(MemoryJobDone::succeeded).containsExactly(true);
        assertThat(this.jobs.indexed()).isEmpty();
    }

    @Test
    void aJobThatKeepsFailingIsGivenUpWithWhySoItDoesNotComeBack(CapturedOutput output) {
        end(WORK, RunStatus.TERMINATED);
        MemoryJobWorker worker = worker(new RunMemory() {
            @Override
            public void finished(RunBoard board, List<ContextId> contexts, RunStatus status) {
                throw new IllegalStateException("store down");
            }
        });

        for (int tries = 1; tries < MemoryJobWorker.TRIES; tries++) {
            assertThat(worker.drain()).isZero();
            assertThat(this.jobs.pending(WORK)).hasSize(1);
        }
        assertThat(worker.drain()).isEqualTo(1);

        assertThat(marks(WORK)).extracting(MemoryJobDone::failure)
                .containsExactly("java.lang.IllegalStateException: store down");
        assertThat(this.jobs.indexed()).isEmpty();
        assertThat(output).contains("was given up after " + MemoryJobWorker.TRIES + " failures");
    }

    /**
     * The end is written in the work's turn, as a pass writes it, so the worker never reads an index
     * entry whose job is still on its way.
     */
    @Test
    void aRunningWorkerPollsUntilAJobArrivesAndTriesAgainAfterTheIndexCouldNotBeRead(CapturedOutput output)
            throws InterruptedException {
        AtomicInteger unreadable = new AtomicInteger(1);
        InMemoryMemoryStore flaky = new InMemoryMemoryStore(this.clock) {
            @Override
            public List<MemoryEntry> visible(WorkId work, MemoryId slice) {
                if (work.equals(BoardMemoryJobs.WORK) && unreadable.getAndDecrement() > 0) {
                    throw new IllegalStateException("store down");
                }
                return super.visible(work, slice);
            }
        };
        BoardMemoryJobs flakyJobs = new BoardMemoryJobs(flaky, this.codec, this.clock);
        PassLocks serial = new PassLocks() {
            @Override
            public synchronized <T> T withLock(WorkId work, Supplier<T> pass) {
                return pass.get();
            }
        };
        MemoryJobWorker worker = new MemoryJobWorker(flakyJobs, this.recording, serial, flaky, this.codec, true,
                Duration.ofMillis(5));

        worker.start();
        try {
            assertThat(worker.isRunning()).isTrue();
            assertThat(worker.isAutoStartup()).isTrue();
            await(() -> unreadable.get() < 0, "the index was never read again");
            serial.withLock(WORK, () -> {
                flakyJobs.recordEnd(new RunBoard(flaky, this.codec, WORK), ended(RunStatus.COMPLETED),
                        List.of(new ContextId("product:billing")));
                return null;
            });
            await(() -> flakyJobs.indexed().isEmpty() && flakyJobs.pending(WORK).isEmpty(), "the job was never done");
        }
        finally {
            worker.stop();
        }

        assertThat(worker.isRunning()).isFalse();
        assertThat(this.heard).containsExactly("REQ-1 completed [product:billing]");
        assertThat(output).contains("The memory jobs could not be read (java.lang.IllegalStateException: store down)");
    }

    @Test
    void aWorkerStoppedDuringAJobFinishesItAndThenStops() throws InterruptedException {
        end(WORK, RunStatus.COMPLETED);
        AtomicReference<MemoryJobWorker> started = new AtomicReference<>();
        MemoryJobWorker worker = new MemoryJobWorker(this.jobs, new RunMemory() {
            @Override
            public void finished(RunBoard board, List<ContextId> contexts, RunStatus status) {
                MemoryJobWorkerTest.this.heard.add(board.work().value() + " " + status.code());
                started.get().stop();
            }
        }, PassLocks.none(), this.memory, this.codec, true, Duration.ofMillis(5));
        started.set(worker);

        worker.start();
        await(() -> this.jobs.indexed().isEmpty(), "the job was never finished");

        assertThat(worker.isRunning()).isFalse();
        assertThat(this.heard).containsExactly("REQ-1 completed");
        assertThat(marks(WORK)).extracting(MemoryJobDone::succeeded).containsExactly(true);
    }

    @Test
    void aDisabledWorkerStartsNoThread() {
        MemoryJobWorker worker = new MemoryJobWorker(this.jobs, this.recording, this.locks, this.memory, this.codec,
                false);

        worker.start();

        assertThat(worker.isRunning()).isFalse();
        assertThat(worker.isAutoStartup()).isFalse();
        worker.stop();
    }

    private MemoryJobWorker worker(RunMemory runMemory) {
        return new MemoryJobWorker(this.jobs, runMemory, this.locks, this.memory, this.codec, false);
    }

    private void end(WorkId work, RunStatus status) {
        this.jobs.recordEnd(new RunBoard(this.memory, this.codec, work), ended(status),
                List.of(new ContextId("product:billing")));
    }

    private static RunState ended(RunStatus status) {
        return new RunState(status, null, null, List.of("product:billing"), 0, 0, 0, 1);
    }

    private static void await(BooleanSupplier condition, String never) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (!condition.getAsBoolean()) {
            assertThat(System.nanoTime()).as(never).isLessThan(deadline);
            Thread.sleep(5);
        }
    }

    private List<MemoryJobDone> marks(WorkId work) {
        return this.memory.visible(work, MemoryId.MEMORY_JOBS).stream()
                .filter(entry -> entry.type().equals(this.codec.typeOf(MemoryJobDone.class)))
                .map(entry -> this.codec.decode(entry, MemoryJobDone.class))
                .toList();
    }
}
