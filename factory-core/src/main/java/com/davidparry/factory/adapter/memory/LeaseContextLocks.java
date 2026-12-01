package com.davidparry.factory.adapter.memory;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextLocks;

/**
 * Context locks kept as leases in a store every instance shares, so the instances take turns on a
 * context; threads in one instance first take turns on a local lock, and only the outermost hold
 * takes the lease. A lease outlives a holder that dies by at most {@code lease}; a live holder
 * renews it every third of that, so long work keeps its turn. Unlike the Postgres locks, the
 * work's writes are not rolled back if it throws.
 */
public final class LeaseContextLocks implements ContextLocks, AutoCloseable {

    /** One store's leases, one per context; each change is a single conditional write. */
    public interface Leases {

        /**
         * Gives {@code owner} the lease until {@code expiresAt} when nobody holds it, its holder's
         * lease ran out before {@code now}, or {@code owner} holds it already.
         *
         * @return false when another owner holds a lease that has not run out
         */
        boolean take(ContextId context, String owner, Instant now, Instant expiresAt);

        /**
         * Moves the expiry of {@code owner}'s lease to {@code expiresAt}.
         *
         * @return false when {@code owner} no longer holds the lease
         */
        boolean renew(ContextId context, String owner, Instant expiresAt);

        /** Ends {@code owner}'s lease, leaving one another owner took since alone. */
        void release(ContextId context, String owner);
    }

    private static final Logger log = LoggerFactory.getLogger(LeaseContextLocks.class);

    private static final Duration RETRY = Duration.ofMillis(50);

    private final Leases leases;

    private final Clock clock;

    private final Duration lease;

    private final String owner = UUID.randomUUID().toString();

    private final Map<String, Held> held = new ConcurrentHashMap<>();

    private final ScheduledExecutorService renewals;

    /** @param store names the renewal thread, {@code factory-<store>-lock-renewal} */
    public LeaseContextLocks(Leases leases, Clock clock, Duration lease, String store) {
        this.leases = Objects.requireNonNull(leases, "leases");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.lease = Objects.requireNonNull(lease, "lease");
        Objects.requireNonNull(store, "store");
        if (lease.toMillis() < 3) {
            throw new IllegalArgumentException("A context lock lease needs at least 3ms, not " + lease);
        }
        this.renewals = Executors.newSingleThreadScheduledExecutor(
                Thread.ofPlatform().daemon().name("factory-" + store + "-lock-renewal").factory());
    }

    @Override
    public void withLock(ContextId context, Runnable work) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(work, "work");
        Held lock = this.held.compute(context.value(), (id, current) -> (current == null ? new Held() : current).use());
        try {
            lock.local.lockInterruptibly();
            try {
                if (lock.local.getHoldCount() == 1) {
                    acquire(context, lock);
                }
                try {
                    work.run();
                }
                finally {
                    if (lock.local.getHoldCount() == 1) {
                        release(context, lock);
                    }
                }
            }
            finally {
                lock.local.unlock();
            }
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted waiting for the lock on context " + context, ex);
        }
        finally {
            this.held.compute(context.value(), (id, current) -> current == null || current.release() ? null : current);
        }
    }

    @Override
    public void close() {
        this.renewals.shutdownNow();
    }

    private void acquire(ContextId context, Held lock) throws InterruptedException {
        while (!take(context)) {
            Thread.sleep(RETRY);
        }
        long every = Math.max(1, this.lease.toMillis() / 3);
        Renewal renewal = new Renewal(context);
        try {
            renewal.future = this.renewals.scheduleWithFixedDelay(renewal, every, every, TimeUnit.MILLISECONDS);
        }
        catch (RejectedExecutionException ex) {
            this.leases.release(context, this.owner);
            throw new IllegalStateException("The context locks are closed", ex);
        }
        lock.renewal = renewal;
    }

    private boolean take(ContextId context) {
        Instant now = this.clock.instant();
        try {
            return this.leases.take(context, this.owner, now, now.plus(this.lease));
        }
        catch (RuntimeException ex) {
            throw new IllegalStateException("The lock on context " + context + " could not be taken", ex);
        }
    }

    private void release(ContextId context, Held lock) {
        Renewal renewal = lock.renewal;
        if (renewal != null) {
            renewal.stop();
            lock.renewal = null;
        }
        try {
            this.leases.release(context, this.owner);
        }
        catch (RuntimeException ex) {
            log.warn("The lease on context {} could not be released; it frees itself within {}", context, this.lease,
                    ex);
        }
    }

    /**
     * Renews one hold's lease until the hold ends or the lease is lost; a renewal that finishes
     * after the hold ended stays quiet.
     */
    private final class Renewal implements Runnable {

        private final ContextId context;

        private volatile boolean stopped;

        private volatile ScheduledFuture<?> future;

        Renewal(ContextId context) {
            this.context = context;
        }

        @Override
        public void run() {
            try {
                if (!LeaseContextLocks.this.leases.renew(this.context, LeaseContextLocks.this.owner,
                        LeaseContextLocks.this.clock.instant().plus(LeaseContextLocks.this.lease)) && !this.stopped) {
                    log.warn("The lock on context {} ran out before its work finished, so another holder may overlap "
                            + "it", this.context);
                    stop();
                }
            }
            catch (RuntimeException ex) {
                if (!this.stopped) {
                    log.warn("The lease on context {} could not be renewed; if it runs out, another instance may take "
                            + "the context", this.context, ex);
                }
            }
        }

        void stop() {
            this.stopped = true;
            this.future.cancel(false);
        }
    }

    /** One context's local lock, kept while any thread uses it. */
    private static final class Held {

        private final ReentrantLock local = new ReentrantLock();

        private int users;

        private Renewal renewal;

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
