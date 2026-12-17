package com.davidparry.factory.adapter.memory;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.run.BoardMemoryJobs;
import com.davidparry.factory.domain.run.MemoryJob;
import com.davidparry.factory.domain.run.PassLocks;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunMemory;

/**
 * Does the {@link MemoryJob}s run ends leave, on one daemon thread, off the passes that left them.
 * For each index entry it takes the work's turn in {@link PassLocks}, so it never runs beside a pass
 * of that work or another instance's worker, calls {@link RunMemory#finished} for every job on the
 * board that is not done, marks each done, and clears the entry. A job that throws is tried again on
 * the next poll; one that failed {@link #TRIES} times in this process is marked given up, with its
 * failure, so it does not come back forever. A crash leaves the entry to the next poll, here or on
 * another instance, which may do a job twice; {@link RunMemory} allows it.
 */
public final class MemoryJobWorker implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(MemoryJobWorker.class);

    /** How long an idle worker waits before reading the index again. */
    public static final Duration POLL = Duration.ofSeconds(1);

    /** How many times one job may fail in this process before it is given up. */
    static final int TRIES = 5;

    private final BoardMemoryJobs jobs;

    private final RunMemory runMemory;

    private final PassLocks locks;

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final boolean enabled;

    private final Duration poll;

    private final Map<String, Integer> failures = new ConcurrentHashMap<>();

    private volatile boolean running;

    private Thread thread;

    public MemoryJobWorker(BoardMemoryJobs jobs, RunMemory runMemory, PassLocks locks, MemoryStore memory,
            MemoryCodec codec, boolean enabled) {
        this(jobs, runMemory, locks, memory, codec, enabled, POLL);
    }

    MemoryJobWorker(BoardMemoryJobs jobs, RunMemory runMemory, PassLocks locks, MemoryStore memory,
            MemoryCodec codec, boolean enabled, Duration poll) {
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.runMemory = Objects.requireNonNull(runMemory, "runMemory");
        this.locks = Objects.requireNonNull(locks, "locks");
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.enabled = enabled;
        this.poll = Objects.requireNonNull(poll, "poll");
    }

    /**
     * Does the jobs of every index entry, oldest first. An entry whose jobs fail stays for the next
     * call and the entries after it are still done.
     *
     * @return how many jobs were done or given up
     */
    public int drain() {
        int done = 0;
        for (BoardMemoryJobs.Indexed indexed : this.jobs.indexed()) {
            try {
                done += this.locks.withLock(indexed.work(), () -> work(indexed));
            }
            catch (RuntimeException ex) {
                log.warn("The memory jobs of {} were not done ({})", indexed.work().value(), ex.toString());
            }
        }
        return done;
    }

    private int work(BoardMemoryJobs.Indexed indexed) {
        RunBoard board = new RunBoard(this.memory, this.codec, indexed.work());
        int done = 0;
        for (BoardMemoryJobs.Pending pending : this.jobs.pending(indexed.work())) {
            this.jobs.done(indexed.work(), pending.sequence(), run(board, pending));
            done++;
        }
        this.jobs.clear(indexed);
        return done;
    }

    /** Null once the job is done, its failure once it has failed {@link #TRIES} times; it throws before that. */
    private String run(RunBoard board, BoardMemoryJobs.Pending pending) {
        String key = board.work().value() + "#" + pending.sequence();
        MemoryJob job = pending.job();
        try {
            this.runMemory.finished(board, job.publishTo().stream().map(ContextId::new).toList(), job.status());
            this.failures.remove(key);
            return null;
        }
        catch (RuntimeException ex) {
            if (this.failures.merge(key, 1, Integer::sum) < TRIES) {
                throw ex;
            }
            this.failures.remove(key);
            log.error("The memory job {} was given up after {} failures ({})", key, TRIES, ex.toString());
            return ex.toString();
        }
    }

    @Override
    public void start() {
        if (!this.enabled) {
            return;
        }
        this.running = true;
        this.thread = new Thread(this::loop, "memory-jobs");
        this.thread.setDaemon(true);
        this.thread.start();
    }

    @Override
    public void stop() {
        this.running = false;
        if (this.thread != null) {
            this.thread.interrupt();
        }
    }

    @Override
    public boolean isRunning() {
        return this.running;
    }

    /** Tests that drive the jobs themselves leave the thread off and call {@link #drain}. */
    @Override
    public boolean isAutoStartup() {
        return this.enabled;
    }

    /** Only {@link #stop} interrupts this thread, and it clears {@code running} first. */
    private void loop() {
        while (this.running) {
            if (drained() == 0 && !pause()) {
                return;
            }
        }
    }

    /** What {@link #drain} did; nothing when the index could not be read, which the next poll tries again. */
    private int drained() {
        try {
            return drain();
        }
        catch (RuntimeException ex) {
            log.warn("The memory jobs could not be read ({})", ex.toString());
            return 0;
        }
    }

    /** Waits one poll; false once {@link #stop} interrupted the wait. */
    private boolean pause() {
        try {
            Thread.sleep(this.poll);
            return true;
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
