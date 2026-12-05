package com.davidparry.factory.adapter.memory;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import com.davidparry.factory.domain.memory.ContextId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(OutputCaptureExtension.class)
class LeaseContextLocksTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final ContextId SEARCH = new ContextId("product:search");

    private final Clock clock = Clock.systemUTC();

    private final StoredLeases store = new StoredLeases();

    private final List<LeaseContextLocks> opened = new ArrayList<>();

    @AfterEach
    void closeLocks() {
        this.opened.forEach(LeaseContextLocks::close);
    }

    @Test
    void theWorkRunsHoldingTheLeaseAndGivesItBackAfter() {
        LeaseContextLocks locks = open(this.store, Duration.ofSeconds(30));
        AtomicReference<String> holder = new AtomicReference<>();

        locks.withLock(BILLING, () -> holder.set(this.store.holder(BILLING)));

        assertThat(holder.get()).isNotNull();
        assertThat(this.store.holder(BILLING)).isNull();
    }

    @Test
    void aNestedHoldOnTheSameContextTakesTheLeaseOnce() {
        LeaseContextLocks locks = open(this.store, Duration.ofSeconds(30));
        AtomicBoolean inner = new AtomicBoolean();

        locks.withLock(BILLING, () -> locks.withLock(BILLING, () -> {
            inner.set(true);
            assertThat(this.store.holder(BILLING)).isNotNull();
        }));

        assertThat(inner).isTrue();
        assertThat(this.store.takes).hasValue(1);
        assertThat(this.store.holder(BILLING)).isNull();
    }

    @Test
    void twoInstancesOnOneStoreTakeTurnsButOtherContextsDoNot() throws Exception {
        LeaseContextLocks first = open(this.store, Duration.ofSeconds(30));
        LeaseContextLocks second = open(this.store, Duration.ofSeconds(30));
        CountDownLatch holding = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CompletableFuture<Void> holder = CompletableFuture.runAsync(() -> first.withLock(BILLING, () -> {
            holding.countDown();
            await(release);
        }));
        assertThat(holding.await(10, TimeUnit.SECONDS)).isTrue();
        AtomicBoolean secondRan = new AtomicBoolean();
        CompletableFuture<Void> waiter = CompletableFuture.runAsync(() -> second.withLock(BILLING, () -> secondRan.set(true)));
        try {
            second.withLock(SEARCH, () -> {
            });
            assertThatThrownBy(() -> waiter.get(300, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
            assertThat(secondRan).isFalse();
        }
        finally {
            release.countDown();
        }
        holder.get(10, TimeUnit.SECONDS);
        waiter.get(10, TimeUnit.SECONDS);
        assertThat(secondRan).isTrue();
    }

    @Test
    void aLeaseWhoseHolderDiedIsTakenOnceItRunsOut() throws Exception {
        Instant runsOut = this.clock.instant().plusMillis(300);
        this.store.take(BILLING, "a-holder-that-died", this.clock.instant(), runsOut);
        AtomicBoolean ran = new AtomicBoolean();

        CompletableFuture.runAsync(() -> open(this.store, Duration.ofSeconds(30)).withLock(BILLING, () -> ran.set(true)))
                .get(10, TimeUnit.SECONDS);

        assertThat(ran).isTrue();
        assertThat(this.clock.instant()).isAfterOrEqualTo(runsOut);
    }

    @Test
    void aHolderRenewsItsLeaseWhileItWorks(CapturedOutput output) {
        LeaseContextLocks locks = open(this.store, Duration.ofMillis(30));

        locks.withLock(BILLING, () -> sleep(Duration.ofMillis(200)));

        assertThat(this.store.renewals.get()).isGreaterThanOrEqualTo(2);
        assertThat(output).doesNotContain("ran out");
    }

    @Test
    void aLeaseLostWhileWorkingIsReported(CapturedOutput output) {
        LeaseContextLocks locks = open(this.store, Duration.ofMillis(30));

        locks.withLock(BILLING, () -> {
            this.store.drop(BILLING);
            sleep(Duration.ofMillis(100));
        });

        assertThat(output.getAll().split("ran out before its work finished", -1)).as("reported once").hasSize(2);
    }

    @Test
    void aRenewalThatFailsIsReportedAndTheWorkGoesOn(CapturedOutput output) {
        this.store.renewFails = true;
        LeaseContextLocks locks = open(this.store, Duration.ofMillis(30));
        AtomicBoolean finished = new AtomicBoolean();

        locks.withLock(BILLING, () -> {
            sleep(Duration.ofMillis(100));
            finished.set(true);
        });

        assertThat(finished).isTrue();
        assertThat(output).contains("The lease on context product:billing could not be renewed");
    }

    @Test
    void aRenewalThatEndsAfterItsHoldStaysQuiet(CapturedOutput output) {
        holdUntilARenewalStarts(() -> false);
        holdUntilARenewalStarts(() -> {
            throw new IllegalStateException("store unreachable");
        });

        assertThat(output).doesNotContain("ran out").doesNotContain("could not be renewed");
    }

    @Test
    void aLeaseThatCannotBeTakenFailsTheWorkAndFreesTheLocalLock() {
        this.store.takeFails = true;
        LeaseContextLocks locks = open(this.store, Duration.ofSeconds(30));
        AtomicBoolean ran = new AtomicBoolean();

        assertThatIllegalStateException().isThrownBy(() -> locks.withLock(BILLING, () -> ran.set(true)))
                .withMessage("The lock on context product:billing could not be taken");
        this.store.takeFails = false;
        locks.withLock(BILLING, () -> ran.set(true));

        assertThat(ran).isTrue();
    }

    @Test
    void aLeaseThatCannotBeGivenBackIsReportedNotThrown(CapturedOutput output) {
        this.store.releaseFails = true;
        LeaseContextLocks locks = open(this.store, Duration.ofSeconds(30));
        AtomicBoolean ran = new AtomicBoolean();

        locks.withLock(BILLING, () -> ran.set(true));

        assertThat(ran).isTrue();
        assertThat(output).contains("The lease on context product:billing could not be released; it frees itself");
    }

    @Test
    void theWorkThrowingStillGivesTheLeaseBack() {
        LeaseContextLocks locks = open(this.store, Duration.ofSeconds(30));

        assertThatIllegalStateException().isThrownBy(() -> locks.withLock(BILLING, () -> {
            throw new IllegalStateException("the work failed");
        }));

        assertThat(this.store.holder(BILLING)).isNull();
    }

    @Test
    void aWaiterThatIsInterruptedGivesUp() throws Exception {
        this.store.take(BILLING, "someone-else", this.clock.instant(), this.clock.instant().plusSeconds(60));
        LeaseContextLocks locks = open(this.store, Duration.ofSeconds(30));
        AtomicReference<Throwable> failure = new AtomicReference<>();
        AtomicBoolean interrupted = new AtomicBoolean();
        Thread waiter = Thread.ofPlatform().start(() -> {
            try {
                locks.withLock(BILLING, () -> {
                });
            }
            catch (RuntimeException ex) {
                failure.set(ex);
                interrupted.set(Thread.currentThread().isInterrupted());
            }
        });
        sleep(Duration.ofMillis(100));

        waiter.interrupt();
        waiter.join(10_000);

        assertThat(failure.get()).isInstanceOf(IllegalStateException.class)
                .hasMessage("Interrupted waiting for the lock on context product:billing");
        assertThat(interrupted).isTrue();
    }

    @Test
    void closedLocksGiveBackTheLeaseTheyTookAndRefuse() {
        LeaseContextLocks locks = open(this.store, Duration.ofSeconds(30));
        locks.close();

        assertThatIllegalStateException().isThrownBy(() -> locks.withLock(BILLING, () -> {
        })).withMessage("The context locks are closed");
        assertThat(this.store.holder(BILLING)).isNull();
    }

    @Test
    void aLeaseTooShortToRenewIsRefused() {
        assertThatIllegalArgumentException().isThrownBy(() -> open(this.store, Duration.ofMillis(2)))
                .withMessageContaining("at least 3ms");
    }

    private LeaseContextLocks open(LeaseContextLocks.Leases leases, Duration lease) {
        LeaseContextLocks locks = new LeaseContextLocks(leases, this.clock, lease, "test");
        this.opened.add(locks);
        return locks;
    }

    /** Holds the lock until a renewal starts, and lets that renewal answer only once the hold ended. */
    private void holdUntilARenewalStarts(BooleanSupplier renewed) {
        CountDownLatch renewing = new CountDownLatch(1);
        CountDownLatch released = new CountDownLatch(1);
        CountDownLatch answered = new CountDownLatch(1);
        LeaseContextLocks.Leases late = new LeaseContextLocks.Leases() {

            @Override
            public boolean take(ContextId context, String owner, Instant now, Instant expiresAt) {
                return LeaseContextLocksTest.this.store.take(context, owner, now, expiresAt);
            }

            @Override
            public boolean renew(ContextId context, String owner, Instant expiresAt) {
                renewing.countDown();
                await(released);
                try {
                    return renewed.getAsBoolean();
                }
                finally {
                    answered.countDown();
                }
            }

            @Override
            public void release(ContextId context, String owner) {
                LeaseContextLocksTest.this.store.release(context, owner);
                released.countDown();
            }
        };

        open(late, Duration.ofMillis(30)).withLock(BILLING, () -> await(renewing));

        await(answered);
        sleep(Duration.ofMillis(100));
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

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration);
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
    }

    /** Leases in a map, as one shared store would keep them. */
    private static final class StoredLeases implements LeaseContextLocks.Leases {

        private final Map<ContextId, Lease> leases = new HashMap<>();

        private final AtomicInteger takes = new AtomicInteger();

        private final AtomicInteger renewals = new AtomicInteger();

        private volatile boolean takeFails;

        private volatile boolean renewFails;

        private volatile boolean releaseFails;

        @Override
        public synchronized boolean take(ContextId context, String owner, Instant now, Instant expiresAt) {
            if (this.takeFails) {
                throw new IllegalStateException("store unreachable");
            }
            Lease current = this.leases.get(context);
            if (current != null && !current.owner().equals(owner) && !current.expiresAt().isBefore(now)) {
                return false;
            }
            this.leases.put(context, new Lease(owner, expiresAt));
            this.takes.incrementAndGet();
            return true;
        }

        @Override
        public synchronized boolean renew(ContextId context, String owner, Instant expiresAt) {
            if (this.renewFails) {
                throw new IllegalStateException("store unreachable");
            }
            Lease current = this.leases.get(context);
            if (current == null || !current.owner().equals(owner)) {
                return false;
            }
            this.leases.put(context, new Lease(owner, expiresAt));
            this.renewals.incrementAndGet();
            return true;
        }

        @Override
        public synchronized void release(ContextId context, String owner) {
            if (this.releaseFails) {
                throw new IllegalStateException("store unreachable");
            }
            this.leases.computeIfPresent(context, (id, current) -> current.owner().equals(owner) ? null : current);
        }

        synchronized String holder(ContextId context) {
            Lease current = this.leases.get(context);
            return current == null ? null : current.owner();
        }

        synchronized void drop(ContextId context) {
            this.leases.remove(context);
        }

        private record Lease(String owner, Instant expiresAt) {
        }
    }
}
