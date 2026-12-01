package com.davidparry.factory.contract;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextLocks;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * What every {@link ContextLocks} adapter must do: a second writer on a context waits until the
 * first is done, and a lock is free again once the work under it throws. Each adapter's test extends
 * this class and supplies its locks through {@link #newLocks}, and can check two instances on one
 * store, or a holder working past its lease, with {@link #waitsForTheHolder}.
 */
public abstract class ContextLocksContract {

    protected static final ContextId BILLING = new ContextId("product:billing");

    /** The locks under test, which every writer in a test shares. */
    protected abstract ContextLocks newLocks();

    @Test
    void aSecondWriterOnAContextWaitsForTheFirst() throws Exception {
        ContextLocks locks = newLocks();
        CountDownLatch held = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicBoolean secondRan = new AtomicBoolean();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> first = pool.submit(() -> locks.withLock(BILLING, () -> {
                held.countDown();
                await(release);
            }));
            assertThat(held.await(10, TimeUnit.SECONDS)).isTrue();
            Future<?> second = pool.submit(() -> locks.withLock(BILLING, () -> secondRan.set(true)));

            assertThatThrownBy(() -> second.get(300, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
            assertThat(secondRan).as("the second writer waits while the first holds the lock").isFalse();

            release.countDown();
            first.get(10, TimeUnit.SECONDS);
            second.get(10, TimeUnit.SECONDS);
            assertThat(secondRan).isTrue();
        }
        finally {
            release.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    void theLockIsFreeAgainOnceTheWorkThrows() throws Exception {
        ContextLocks locks = newLocks();
        AtomicBoolean ran = new AtomicBoolean();

        assertThatIllegalStateException().isThrownBy(() -> locks.withLock(BILLING, () -> {
            throw new IllegalStateException("the work failed");
        }));
        CompletableFuture.runAsync(() -> locks.withLock(BILLING, () -> ran.set(true))).get(10, TimeUnit.SECONDS);

        assertThat(ran).as("another thread gets the lock").isTrue();
    }

    /**
     * Checks that {@code second} waits for {@code held} while {@code first} holds the lock on
     * {@link #BILLING}, and gets it once {@code first} is done: two instances on one store, or a
     * holder working past its lease.
     */
    protected static void waitsForTheHolder(ContextLocks first, ContextLocks second, Duration held) throws Exception {
        CountDownLatch holding = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicBoolean secondRan = new AtomicBoolean();
        CompletableFuture<Void> holder = CompletableFuture.runAsync(() -> first.withLock(BILLING, () -> {
            holding.countDown();
            await(release);
        }));
        assertThat(holding.await(10, TimeUnit.SECONDS)).isTrue();
        CompletableFuture<Void> waiter = CompletableFuture.runAsync(() -> second.withLock(BILLING, () -> secondRan.set(true)));
        try {
            assertThatThrownBy(() -> waiter.get(held.toMillis(), TimeUnit.MILLISECONDS))
                    .isInstanceOf(TimeoutException.class);
            assertThat(secondRan).as("the other instance waits while the first holds the lock").isFalse();
        }
        finally {
            release.countDown();
        }
        holder.get(10, TimeUnit.SECONDS);
        waiter.get(10, TimeUnit.SECONDS);
        assertThat(secondRan).isTrue();
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("never released");
            }
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
    }
}
