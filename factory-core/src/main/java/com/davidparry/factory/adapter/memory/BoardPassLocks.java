package com.davidparry.factory.adapter.memory;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.adapter.agent.CheckoutPassBarrier;
import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.domain.memory.BoardFence;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.PassLocks;

/**
 * Pass locks kept as leases on each work's lease board, in the board store every instance shares, so
 * the instances take turns on a work; threads in one instance first take turns on a local lock, and
 * only the outermost hold takes the lease. A lease is an entry in {@link MemoryId#PASS_LEASES} naming
 * the instance that holds it and when it runs out. An instance takes the turn by appending its lease
 * at the head it read once the newest lease has run out, so of two instances that try together one
 * writes and the other reads again. A lease outlives a holder that dies by at most {@code lease}; a
 * live holder renews it every third of that, so a long pass keeps its turn, and gives it back when
 * the pass returns or throws. A waiter pauses 50 ms through its {@link Sleeper} between reads of the
 * board. A lease that ran out is still renewed while no other instance took it. A new holder
 * installs a fresh fence on the work board before running; the previous holder can no longer
 * write there. Renewals still use only the legacy lease board, leaving in-progress board snapshots
 * valid. The lease's stored shape and reserved board are unchanged. Drain older processes before
 * enabling fencing: older code takes the same lease but does not publish or honor the work fence.
 */
public final class BoardPassLocks implements PassLocks, AutoCloseable {

    static final int GIVE_TRIES = 3;

    private static final int FENCE_TRIES = 5;

    private static final Logger log = LoggerFactory.getLogger(BoardPassLocks.class);

    private static final Duration RETRY = Duration.ofMillis(50);

    private static final Producer WRITER = Producer.source("run-driver");

    private static final long GIVEN_BACK = 0;

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final Clock clock;

    private final Sleeper sleeper;

    private final Duration lease;

    private final @Nullable Path sandbox;

    private final String owner = UUID.randomUUID().toString();

    private final Map<String, Held> held = new ConcurrentHashMap<>();

    private final ScheduledExecutorService renewals;

    /** For callers without shared checkouts. */
    public BoardPassLocks(MemoryStore memory, MemoryCodec codec, Clock clock, Sleeper sleeper, Duration lease) {
        this(memory, codec, clock, sleeper, lease, null);
    }

    /** {@code sandbox} must be the same checkout root the driver uses, when there is one. */
    public BoardPassLocks(MemoryStore memory, MemoryCodec codec, Clock clock, Sleeper sleeper, Duration lease,
            @Nullable Path sandbox) {
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.sleeper = Objects.requireNonNull(sleeper, "sleeper");
        this.lease = Objects.requireNonNull(lease, "lease");
        this.sandbox = sandbox;
        if (lease.toMillis() < 3) {
            throw new IllegalArgumentException("A pass lease needs at least 3ms, not " + lease);
        }
        this.renewals = Executors.newSingleThreadScheduledExecutor(
                Thread.ofPlatform().daemon().name("factory-pass-lease-renewal").factory());
    }

    @Override
    public <T> T withLock(WorkId work, Supplier<T> pass) {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(pass, "pass");
        Held lock = this.held.compute(work.value(), (id, current) -> (current == null ? new Held() : current).use());
        try {
            lock.local.lockInterruptibly();
            try {
                if (lock.local.getHoldCount() != 1) {
                    BoardFence.check(this.memory, work);
                    return pass.get();
                }
                String token = this.owner + ":" + UUID.randomUUID();
                Renewal renewal = acquire(work, token);
                try {
                    return new BoardFence(work, token).during(() -> {
                        BoardFence.check(this.memory, work);
                        return pass.get();
                    });
                }
                finally {
                    renewal.stop();
                    give(work, renewal.board, token);
                }
            }
            finally {
                lock.local.unlock();
            }
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted waiting for the turn of work " + work, ex);
        }
        finally {
            this.held.compute(work.value(), (id, current) -> current.release() ? null : current);
        }
    }

    @Override
    public void close() {
        this.renewals.shutdownNow();
    }

    private Renewal acquire(WorkId work, String token) {
        WorkId board = PassLocks.board(work);
        while (!tryAcquire(work, board, token)) {
            this.sleeper.sleep(RETRY);
        }
        Renewal renewal = new Renewal(work, board, token);
        try {
            renewal.schedule(Math.max(1, this.lease.toMillis() / 3));
        }
        catch (RejectedExecutionException ex) {
            give(work, board, token);
            throw new IllegalStateException("The pass locks are closed", ex);
        }
        return renewal;
    }

    private boolean tryAcquire(WorkId work, WorkId board, String token) {
        if (this.sandbox == null) {
            return takeAndFence(work, board, token);
        }
        // Most waiters need not touch the sandbox. Inside the barrier take rereads the lease.
        if (activeOther(board, this.clock.millis())) {
            return false;
        }
        return CheckoutPassBarrier.within(this.sandbox, work, () -> takeAndFence(work, board, token));
    }

    private boolean takeAndFence(WorkId work, WorkId board, String token) {
        if (!take(work, board, token)) {
            return false;
        }
        try {
            return fence(work, board, token);
        }
        catch (RuntimeException failure) {
            give(work, board, token);
            throw failure;
        }
    }

    private boolean fence(WorkId work, WorkId board, String token) {
        MemoryConflictException last = null;
        for (int tries = 0; tries < FENCE_TRIES; tries++) {
            // Read the work head BEFORE verifying the lease. A displaced claimant that has
            // already verified the lease cannot CAS over a successor's published owner.
            long head = this.memory.head(work);
            if (!holds(board, token)) {
                return false;
            }
            try {
                this.memory.append(work, head, WRITER, List.of(new NewEntry(BoardFence.OWNER, BoardFence.TYPE, token)));
                return true;
            }
            catch (MemoryConflictException moved) {
                // Retry from a fresh head and prove the same lease still belongs to this claimant.
                last = moved;
            }
        }
        throw new IllegalStateException("The board fence of work " + work + " could not be installed", last);
    }

    /**
     * Appends this instance's lease unless another instance holds one that has not run out. False
     * while it does, or when another write moved the board after it was read.
     */
    private boolean take(WorkId work, WorkId board, String token) {
        try {
            long head = this.memory.head(board);
            long now = this.clock.millis();
            if (activeOther(board, now)) {
                return false;
            }
            write(board, head, token, now + this.lease.toMillis());
            return true;
        }
        catch (MemoryConflictException moved) {
            return false;
        }
        catch (RuntimeException ex) {
            throw new IllegalStateException("The turn of work " + work + " could not be taken", ex);
        }
    }

    /**
     * Moves this instance's lease on while the newest lease is still its own, one that ran out
     * included. False once it was given back or another instance took it.
     */
    private boolean renew(WorkId board, String token) {
        long head = this.memory.head(board);
        if (!holds(board, token)) {
            return false;
        }
        try {
            write(board, head, token, this.clock.millis() + this.lease.toMillis());
        }
        catch (MemoryConflictException moved) {
            // Another write came first; the next renewal reads the board again.
        }
        return true;
    }

    private boolean activeOther(WorkId board, long now) {
        return newest(board).filter(lease -> !lease.owner().startsWith(this.owner + ":")
                && lease.expiresAtMillis() > now).isPresent();
    }

    private boolean holds(WorkId board, String token) {
        return newest(board).filter(lease -> lease.owner().equals(token) && lease.expiresAtMillis() != GIVEN_BACK)
                .isPresent();
    }

    private void give(WorkId work, WorkId board, String token) {
        try {
            handBack(board, token);
        }
        catch (RuntimeException ex) {
            log.warn("The turn of work {} could not be given back; it frees itself within {}", work, this.lease, ex);
        }
    }

    /**
     * Writes this instance's lease given back, leaving alone one another instance took since; when a
     * renewal still under way or another instance wrote first, it reads the board again.
     */
    private void handBack(WorkId board, String token) {
        MemoryConflictException last = null;
        for (int tries = 0; tries < GIVE_TRIES; tries++) {
            long head = this.memory.head(board);
            if (!holds(board, token)) {
                return;
            }
            try {
                write(board, head, token, GIVEN_BACK);
                return;
            }
            catch (MemoryConflictException conflict) {
                last = conflict;
            }
        }
        throw last;
    }

    private Optional<Lease> newest(WorkId board) {
        return this.memory.latest(board, MemoryId.PASS_LEASES).map(entry -> this.codec.decode(entry, Lease.class));
    }

    private void write(WorkId board, long head, String token, long expiresAtMillis) {
        this.memory.append(board, head, WRITER,
                List.of(this.codec.entry(MemoryId.PASS_LEASES, new Lease(token, expiresAtMillis))));
    }

    /** An instance's turn on a work until {@code expiresAtMillis}; a lease given back runs out at 0. */
    record Lease(String owner, long expiresAtMillis) {
    }

    /**
     * Renews one hold's lease until the hold ends or another instance takes the lease; a renewal that
     * finishes after the hold ended stays quiet.
     */
    private final class Renewal implements Runnable {

        private final WorkId work;

        private final WorkId board;

        private final String token;

        private volatile boolean stopped;

        private ScheduledFuture<?> future;

        Renewal(WorkId work, WorkId board, String token) {
            this.work = work;
            this.board = board;
            this.token = token;
        }

        synchronized void schedule(long every) {
            this.future = BoardPassLocks.this.renewals.scheduleWithFixedDelay(this, every, every,
                    TimeUnit.MILLISECONDS);
        }

        @Override
        public void run() {
            try {
                if (!renew(this.board, this.token) && !this.stopped) {
                    log.warn("The turn of work {} ran out before its pass finished and another instance took it, "
                            + "so the previous pass is being fenced", this.work);
                    stop();
                }
            }
            catch (RuntimeException ex) {
                if (!this.stopped) {
                    log.warn("The turn of work {} could not be renewed; if it runs out, another pass may take the "
                            + "work", this.work, ex);
                }
            }
        }

        synchronized void stop() {
            this.stopped = true;
            this.future.cancel(false);
        }
    }

    /** One work's local lock, kept while any thread uses it. */
    private static final class Held {

        private final ReentrantLock local = new ReentrantLock();

        private int users;

        Held use() {
            this.users++;
            return this;
        }

        /** Whether the last user is gone. */
        boolean release() {
            return --this.users == 0;
        }
    }
}
