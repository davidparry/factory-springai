package com.davidparry.factory.adapter.redis;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.locks.Lock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.integration.redis.util.RedisLockRegistry;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextLocks;

/**
 * Redis leases, so every instance on the Redis takes its turn on a context. A lease outlives a
 * holder that dies by at most {@code lease}; a live holder renews it every third of that, so long
 * work keeps its turn. Unlike the Postgres locks, the work's writes are not rolled back if it
 * throws.
 */
public final class RedisContextLocks implements ContextLocks, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(RedisContextLocks.class);

    private final RedisLockRegistry registry;

    private final ThreadPoolTaskScheduler renewals = new ThreadPoolTaskScheduler();

    public RedisContextLocks(RedisConnectionFactory connections, String keyPrefix, Duration lease) {
        Objects.requireNonNull(connections, "connections");
        Objects.requireNonNull(lease, "lease");
        if (lease.toMillis() < 3) {
            throw new IllegalArgumentException("A context lock lease needs at least 3ms, not " + lease);
        }
        this.renewals.setThreadNamePrefix("factory-redis-lock-renewal-");
        this.renewals.setDaemon(true);
        this.renewals.setErrorHandler(RedisContextLocks::renewalFailed);
        this.renewals.initialize();
        this.registry = new RedisLockRegistry(connections, new RedisKeys(keyPrefix).shared("locks", "context"), lease);
        this.registry.setRenewalTaskScheduler(this.renewals);
    }

    @Override
    public void withLock(ContextId context, Runnable work) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(work, "work");
        Lock lock = this.registry.obtain(context.value());
        try {
            lock.lockInterruptibly();
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted waiting for the lock on context " + context, ex);
        }
        try {
            work.run();
        }
        finally {
            unlock(lock, context);
        }
    }

    @Override
    public void close() {
        this.registry.destroy();
        this.renewals.shutdown();
    }

    /** Releasing a lock interrupts a renewal in flight; only other failures put the lease at risk. */
    static boolean renewalFailed(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof InterruptedException) {
                return false;
            }
        }
        log.warn("A context lock lease could not be renewed; if it runs out, another instance may take the context",
                failure);
        return true;
    }

    private static void unlock(Lock lock, ContextId context) {
        try {
            lock.unlock();
        }
        catch (RuntimeException ex) {
            log.warn("The lock on context {} was lost before its work finished, so another holder may have overlapped it",
                    context, ex);
        }
    }
}
