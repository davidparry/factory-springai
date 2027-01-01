package com.davidparry.factory.adapter.memory;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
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
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.domain.memory.BoardFence;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.PassLocks;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(OutputCaptureExtension.class)
class BoardPassLocksTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private static final WorkId OTHER = new WorkId("REQ-2");

    private final Clock clock = Clock.systemUTC();

    private final JsonMemoryCodec codec = JsonFixtures.codec();

    private final FlakyStore store = new FlakyStore(new InMemoryMemoryStore(this.clock));

    private final List<BoardPassLocks> opened = new ArrayList<>();

    @AfterEach
    void closeLocks() {
        this.opened.forEach(BoardPassLocks::close);
    }

    @Test
    void aPassRunsHoldingItsWorksTurnOnTheLeaseBoardAndGivesItBackAfter() {
        BoardPassLocks locks = open(Duration.ofSeconds(30));
        AtomicReference<BoardPassLocks.Lease> during = new AtomicReference<>();

        String result = locks.withLock(WORK, () -> {
            during.set(newest(WORK));
            return "done";
        });

        assertThat(result).isEqualTo("done");
        assertThat(during.get().expiresAtMillis()).isGreaterThan(this.clock.millis());
        assertThat(newest(WORK).owner()).isEqualTo(during.get().owner());
        assertThat(newest(WORK).expiresAtMillis()).as("given back").isZero();
        assertThat(this.store.latest(WORK, BoardFence.OWNER)).get()
                .extracting(MemoryEntry::type, MemoryEntry::payload)
                .containsExactly(BoardFence.TYPE, during.get().owner());
        assertThat(PassLocks.board(WORK).value()).startsWith("pass-lease-");
    }

    @Test
    void aNestedHoldOnTheSameWorkTakesTheTurnOnce() {
        BoardPassLocks locks = open(Duration.ofSeconds(30));

        String inner = locks.withLock(WORK, () -> locks.withLock(WORK, () -> {
            assertThat(this.store.visible(WORK, BoardFence.OWNER)).hasSize(1);
            return "inner";
        }));

        assertThat(inner).isEqualTo("inner");
        assertThat(leases(WORK)).as("taken once, given back once").hasSize(2);
    }

    @Test
    void successiveHoldsByOneInstanceUseDifferentTokens() {
        BoardPassLocks locks = open(Duration.ofSeconds(30));

        String first = locks.withLock(WORK, () -> newest(WORK).owner());
        String second = locks.withLock(WORK, () -> newest(WORK).owner());

        assertThat(first).isNotEqualTo(second);
        assertThat(this.store.visible(WORK, BoardFence.OWNER)).extracting(MemoryEntry::payload)
                .containsExactly(first, second);
    }

    @Test
    void aFailedFencePublicationGivesBackTheLeaseBeforeRethrowing() {
        BoardPassLocks locks = open(Duration.ofSeconds(30));
        IllegalStateException failure = new IllegalStateException("work board unavailable");
        this.store.beforeFence = () -> {
            throw failure;
        };

        assertThatThrownBy(() -> locks.withLock(WORK, BoardPassLocksTest::unexpectedPass)).isSameAs(failure);
        String failedToken = assertUnpublishedLeaseWasGivenBack();

        this.store.beforeFence = null;
        BoardPassLocks successor = open(Duration.ofDays(1), pause -> {
            throw new AssertionError("A returned lease must not make its successor wait");
        });
        String winningToken = successor.withLock(WORK, () -> newest(WORK).owner());
        assertThat(winningToken).isNotEqualTo(failedToken);
        assertThat(this.store.visible(WORK, BoardFence.OWNER)).extracting(MemoryEntry::payload)
                .containsExactly(winningToken);
        assertThat(newest(WORK).expiresAtMillis()).isZero();
    }

    @Test
    void repeatedFenceConflictsExhaustTheRetriesWithoutOverwritingCompetingWrites() {
        BoardPassLocks locks = open(Duration.ofDays(1));
        List<String> competingWrites = new ArrayList<>();
        this.store.beforeFence = () -> {
            String payload = "competing write " + (competingWrites.size() + 1);
            competingWrites.add(payload);
            this.store.append(WORK, this.store.head(WORK), Producer.source("test"),
                    List.of(new NewEntry(MemoryId.DECISIONS, "Decision", payload)));
            if (competingWrites.size() == 5) {
                this.store.beforeFence = null;
            }
        };

        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> locks.withLock(WORK, BoardPassLocksTest::unexpectedPass));

        assertThat(failure).hasMessage("The board fence of work REQ-1 could not be installed")
                .hasCauseInstanceOf(MemoryConflictException.class);
        MemoryConflictException conflict = (MemoryConflictException) failure.getCause();
        assertThat(conflict.work()).isEqualTo(WORK);
        assertThat(conflict.expectedHead()).isEqualTo(4);
        assertThat(conflict.actualHead()).isEqualTo(5);
        assertThat(competingWrites).hasSize(5);
        assertThat(this.store.history(WORK)).extracting(MemoryEntry::payload)
                .containsExactlyElementsOf(competingWrites);
        String failedToken = assertUnpublishedLeaseWasGivenBack();

        String retryToken = locks.withLock(WORK, () -> newest(WORK).owner());
        assertThat(retryToken).isNotEqualTo(failedToken);
        assertThat(this.store.visible(WORK, BoardFence.OWNER)).extracting(MemoryEntry::payload)
                .containsExactly(retryToken);
        assertThat(newest(WORK).expiresAtMillis()).isZero();
    }

    @Test
    void aDisplacedClaimantCannotPublishItsTokenOverTheNewOwner() throws Exception {
        CountDownLatch beforeFence = new CountDownLatch(1);
        CountDownLatch completeOldWrite = new CountDownLatch(1);
        CountDownLatch oldClaimantWaits = new CountDownLatch(1);
        this.store.beforeFence = () -> {
            this.store.beforeFence = null;
            beforeFence.countDown();
            await(completeOldWrite);
        };
        BoardPassLocks first = open(Duration.ofSeconds(30), pause -> {
            oldClaimantWaits.countDown();
            sleep(pause);
        });
        BoardPassLocks second = open(Duration.ofSeconds(30));
        CompletableFuture<String> firstResult = CompletableFuture.supplyAsync(
                () -> first.withLock(WORK, () -> newest(WORK).owner()));

        try {
            await(beforeFence);
            String displaced = newest(WORK).owner();
            lease(WORK, displaced, this.clock.millis() - 1);
            String winner = second.withLock(WORK, () -> {
                completeOldWrite.countDown();
                await(oldClaimantWaits);
                String token = newest(WORK).owner();
                assertThat(this.store.visible(WORK, BoardFence.OWNER)).extracting(MemoryEntry::payload)
                        .containsExactly(token);
                return token;
            });

            String next = firstResult.get(10, TimeUnit.SECONDS);
            assertThat(this.store.visible(WORK, BoardFence.OWNER)).extracting(MemoryEntry::payload)
                    .containsExactly(winner, next);
        }
        finally {
            completeOldWrite.countDown();
        }
    }

    @Test
    void twoInstancesOnOneStoreTakeTurnsButOtherWorksDoNot() throws Exception {
        BoardPassLocks first = open(Duration.ofSeconds(30));
        BoardPassLocks second = open(Duration.ofSeconds(30));
        CountDownLatch holding = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CompletableFuture<Void> holder = CompletableFuture.runAsync(() -> first.withLock(WORK, () -> {
            holding.countDown();
            await(release);
            return null;
        }));
        assertThat(holding.await(10, TimeUnit.SECONDS)).isTrue();
        AtomicBoolean secondRan = new AtomicBoolean();
        CompletableFuture<Void> waiter = CompletableFuture.runAsync(() -> second.withLock(WORK, () -> {
            secondRan.set(true);
            return null;
        }));
        try {
            assertThat(second.withLock(OTHER, () -> "other")).isEqualTo("other");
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
    void anotherThreadOfTheSameInstanceWaitsForTheHolder() throws Exception {
        BoardPassLocks locks = open(Duration.ofSeconds(30));
        CountDownLatch holding = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CompletableFuture<Void> holder = CompletableFuture.runAsync(() -> locks.withLock(WORK, () -> {
            holding.countDown();
            await(release);
            return null;
        }));
        assertThat(holding.await(10, TimeUnit.SECONDS)).isTrue();
        CompletableFuture<String> waiter = CompletableFuture.supplyAsync(() -> locks.withLock(WORK, () -> "second"));
        try {
            assertThatThrownBy(() -> waiter.get(300, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
        }
        finally {
            release.countDown();
        }
        holder.get(10, TimeUnit.SECONDS);
        assertThat(waiter.get(10, TimeUnit.SECONDS)).isEqualTo("second");
    }

    @Test
    void aTurnWhoseHolderDiedIsTakenOnceItRunsOut() throws Exception {
        long runsOut = this.clock.millis() + 300;
        lease(WORK, "a-holder-that-died", runsOut);

        String ran = CompletableFuture.supplyAsync(() -> open(Duration.ofSeconds(30)).withLock(WORK, () -> "ran"))
                .get(10, TimeUnit.SECONDS);

        assertThat(ran).isEqualTo("ran");
        assertThat(this.clock.millis()).isGreaterThanOrEqualTo(runsOut);
    }

    @Test
    void aHolderRenewsItsTurnWhileItsPassRuns(CapturedOutput output) {
        BoardPassLocks locks = open(Duration.ofMillis(30));

        locks.withLock(WORK, () -> eventually(() -> leases(WORK).size() >= 3));

        assertThat(leases(WORK)).as("taken, renewed at least twice, given back").hasSizeGreaterThanOrEqualTo(4);
        assertThat(output).doesNotContain("ran out").doesNotContain("could not be renewed");
    }

    @Test
    void aTurnThatRanOutButNobodyTookIsRenewedQuietly(CapturedOutput output) {
        BoardPassLocks locks = open(Duration.ofMillis(30));

        locks.withLock(WORK, () -> {
            String owner = newest(WORK).owner();
            lease(WORK, owner, this.clock.millis() - 1_000);
            return eventually(() -> newest(WORK).expiresAtMillis() > this.clock.millis());
        });

        assertThat(output).doesNotContain("ran out");
    }

    @Test
    void aTurnLostWhileThePassRunsIsReportedOnceAndLeftToItsNewHolder(CapturedOutput output) {
        BoardPassLocks locks = open(Duration.ofMillis(30));

        locks.withLock(WORK, () -> {
            lease(WORK, "someone-else", this.clock.millis() + 60_000);
            return eventually(() -> output.getAll().contains("another instance took it"));
        });

        assertThat(output.getAll().split("ran out before its pass finished", -1)).as("reported once").hasSize(2);
        assertThat(newest(WORK).owner()).isEqualTo("someone-else");
    }

    @Test
    void aRenewalThatFailsIsReportedAndThePassGoesOn(CapturedOutput output) {
        BoardPassLocks locks = open(Duration.ofMillis(30));

        String finished = locks.withLock(WORK, () -> {
            this.store.renewalsFail = true;
            eventually(() -> output.getAll().contains("The turn of work REQ-1 could not be renewed"));
            this.store.renewalsFail = false;
            return "finished";
        });

        assertThat(finished).isEqualTo("finished");
    }

    @Test
    void aRenewalThatEndsAfterItsHoldStaysQuiet(CapturedOutput output) {
        holdUntilARenewalStarts(false);
        holdUntilARenewalStarts(true);

        assertThat(output).doesNotContain("ran out").doesNotContain("could not be renewed");
    }

    @Test
    void aWriteThatMovedTheBoardFirstIsReadAgain(CapturedOutput output) {
        this.store.conflicts.set(1);
        BoardPassLocks locks = open(Duration.ofMillis(30));

        locks.withLock(WORK, () -> {
            assertThat(this.store.conflicts).as("the take read the board again").hasValue(0);
            this.store.renewalConflicts.set(1);
            eventually(() -> this.store.renewalConflicts.get() == 0);
            int written = leases(WORK).size();
            return eventually(() -> leases(WORK).size() > written);
        });

        assertThat(newest(WORK).expiresAtMillis()).isZero();
        assertThat(output).doesNotContain("ran out").doesNotContain("could not be");
    }

    @Test
    void aGiveBackThatLosesTheWriteReadsTheBoardAgain(CapturedOutput output) {
        BoardPassLocks locks = open(Duration.ofSeconds(30));

        locks.withLock(WORK, () -> {
            this.store.conflicts.set(1);
            return "ran";
        });

        assertThat(this.store.conflicts).hasValue(0);
        assertThat(newest(WORK).expiresAtMillis()).isZero();
        assertThat(output).doesNotContain("could not be given back");
    }

    @Test
    void aGiveBackThatKeepsLosingTheWriteIsReported(CapturedOutput output) {
        BoardPassLocks locks = open(Duration.ofSeconds(30));

        locks.withLock(WORK, () -> {
            this.store.conflicts.set(BoardPassLocks.GIVE_TRIES);
            return "ran";
        });

        assertThat(this.store.conflicts).hasValue(0);
        assertThat(newest(WORK).expiresAtMillis()).as("still held").isGreaterThan(this.clock.millis());
        assertThat(output).contains("The turn of work REQ-1 could not be given back; it frees itself within PT30S");
    }

    @Test
    void aTurnThatCannotBeTakenFailsThePassAndFreesTheLocalLock() {
        BoardPassLocks locks = open(Duration.ofSeconds(30));
        this.store.failing = true;

        assertThatIllegalStateException().isThrownBy(() -> locks.withLock(WORK, () -> "never"))
                .withMessage("The turn of work REQ-1 could not be taken");
        this.store.failing = false;

        assertThat(locks.withLock(WORK, () -> "ran")).isEqualTo("ran");
    }

    @Test
    void aTurnThatCannotBeGivenBackIsReportedAndThisInstanceTakesItAgainAtOnce(CapturedOutput output) {
        BoardPassLocks locks = open(Duration.ofSeconds(30));

        String ran = locks.withLock(WORK, () -> {
            this.store.failing = true;
            return "ran";
        });
        this.store.failing = false;

        assertThat(ran).isEqualTo("ran");
        assertThat(output).contains("The turn of work REQ-1 could not be given back; it frees itself within PT30S");
        assertThat(newest(WORK).expiresAtMillis()).as("still held").isGreaterThan(this.clock.millis());
        assertThat(locks.withLock(WORK, () -> "again")).isEqualTo("again");
    }

    @Test
    void thePassThrowingStillGivesTheTurnBack() {
        BoardPassLocks locks = open(Duration.ofSeconds(30));

        assertThatIllegalStateException().isThrownBy(() -> locks.withLock(WORK, () -> {
            throw new IllegalStateException("the pass failed");
        }));

        assertThat(newest(WORK).expiresAtMillis()).isZero();
    }

    @Test
    void aWaiterPausesThroughItsSleeperUntilTheTurnIsFree() {
        lease(WORK, "someone-else", this.clock.millis() + 60_000);
        List<Duration> pauses = new ArrayList<>();
        BoardPassLocks locks = open(Duration.ofSeconds(30), pause -> {
            pauses.add(pause);
            if (pauses.size() == 2) {
                lease(WORK, "someone-else", 0);
            }
        });

        assertThat(locks.withLock(WORK, () -> "ran")).isEqualTo("ran");
        assertThat(pauses).containsExactly(Duration.ofMillis(50), Duration.ofMillis(50));
    }

    @Test
    void aLiveForeignLeaseKeepsTheWaiterOutOfTheSandbox(@TempDir Path temp) {
        Path sandbox = temp.resolve("checkout");
        BoardPassLocks.Lease incumbent = new BoardPassLocks.Lease("someone-else", Long.MAX_VALUE);
        lease(WORK, incumbent.owner(), incumbent.expiresAtMillis());
        List<Duration> pauses = new ArrayList<>();
        try (BoardPassLocks locks = new BoardPassLocks(this.store, this.codec, this.clock, pause -> {
            pauses.add(pause);
            assertThat(pauses).hasSize(1);
            assertThat(sandbox).doesNotExist();
            assertThat(newest(WORK)).isEqualTo(incumbent);
            assertThat(leases(WORK)).hasSize(1);
            assertThat(this.store.visible(WORK, BoardFence.OWNER)).isEmpty();
            lease(WORK, incumbent.owner(), 0);
        }, Duration.ofDays(1), sandbox)) {
            String owner = locks.withLock(WORK, () -> {
                assertThat(sandbox).isDirectory();
                assertThat(newest(WORK).expiresAtMillis()).isGreaterThan(this.clock.millis());
                return newest(WORK).owner();
            });

            assertThat(pauses).containsExactly(Duration.ofMillis(50));
            assertThat(owner).isNotEqualTo(incumbent.owner());
            assertThat(this.store.visible(WORK, BoardFence.OWNER)).extracting(MemoryEntry::payload)
                    .containsExactly(owner);
            assertThat(newest(WORK)).isEqualTo(new BoardPassLocks.Lease(owner, 0));
        }
    }

    @Test
    void aWaiterInterruptedBeforeItsTurnGivesUp() throws Exception {
        BoardPassLocks locks = open(Duration.ofSeconds(30));
        CountDownLatch holding = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CompletableFuture<Void> holder = CompletableFuture.runAsync(() -> locks.withLock(WORK, () -> {
            holding.countDown();
            await(release);
            return null;
        }));
        assertThat(holding.await(10, TimeUnit.SECONDS)).isTrue();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        AtomicBoolean interrupted = new AtomicBoolean();
        Thread waiter = Thread.ofPlatform().start(() -> {
            try {
                locks.withLock(WORK, () -> "never");
            }
            catch (RuntimeException ex) {
                failure.set(ex);
                interrupted.set(Thread.currentThread().isInterrupted());
            }
        });
        eventually(() -> waiter.getState() == Thread.State.WAITING);

        waiter.interrupt();
        waiter.join(10_000);
        release.countDown();
        holder.get(10, TimeUnit.SECONDS);

        assertThat(failure.get()).isInstanceOf(IllegalStateException.class)
                .hasMessage("Interrupted waiting for the turn of work REQ-1");
        assertThat(interrupted).isTrue();
        assertThat(locks.withLock(WORK, () -> "after")).isEqualTo("after");
    }

    @Test
    void closedLocksGiveBackTheTurnTheyTookAndRefuse() {
        BoardPassLocks locks = open(Duration.ofSeconds(30));
        locks.close();

        assertThatIllegalStateException().isThrownBy(() -> locks.withLock(WORK, () -> "never"))
                .withMessage("The pass locks are closed");
        assertThat(newest(WORK).expiresAtMillis()).isZero();
    }

    @Test
    void aLeaseTooShortToRenewIsRefused() {
        assertThatIllegalArgumentException().isThrownBy(() -> open(Duration.ofMillis(2)))
                .withMessageContaining("at least 3ms");
    }

    private BoardPassLocks open(Duration lease) {
        return open(lease, BoardPassLocksTest::sleep);
    }

    private BoardPassLocks open(Duration lease, Sleeper sleeper) {
        BoardPassLocks locks = new BoardPassLocks(this.store, this.codec, this.clock, sleeper, lease);
        this.opened.add(locks);
        return locks;
    }

    /** Holds the turn until a renewal starts, and lets that renewal read the board only once the hold ended. */
    private void holdUntilARenewalStarts(boolean renewalFails) {
        CountDownLatch renewing = new CountDownLatch(1);
        CountDownLatch released = new CountDownLatch(1);
        CountDownLatch answered = new CountDownLatch(1);
        this.store.onRenewal = () -> {
            renewing.countDown();
            await(released);
            this.store.onRenewal = null;
            this.store.renewalsFail = renewalFails;
            answered.countDown();
        };

        open(Duration.ofMillis(30)).withLock(WORK, () -> {
            await(renewing);
            return null;
        });
        released.countDown();

        await(answered);
        sleep(Duration.ofMillis(100));
        this.store.renewalsFail = false;
    }

    private BoardPassLocks.Lease newest(WorkId work) {
        return this.store.latest(PassLocks.board(work), MemoryId.PASS_LEASES)
                .map(entry -> this.codec.decode(entry, BoardPassLocks.Lease.class)).orElseThrow();
    }

    private List<MemoryEntry> leases(WorkId work) {
        return this.store.visible(PassLocks.board(work), MemoryId.PASS_LEASES);
    }

    private String assertUnpublishedLeaseWasGivenBack() {
        List<BoardPassLocks.Lease> turns = leases(WORK).stream()
                .map(entry -> this.codec.decode(entry, BoardPassLocks.Lease.class)).toList();
        assertThat(turns).as("one take and one handback").hasSize(2);
        BoardPassLocks.Lease taken = turns.getFirst();
        assertThat(taken.expiresAtMillis()).isPositive();
        assertThat(turns.getLast()).isEqualTo(new BoardPassLocks.Lease(taken.owner(), 0));
        assertThat(this.store.visible(WORK, BoardFence.OWNER)).isEmpty();
        return taken.owner();
    }

    private static String unexpectedPass() {
        throw new AssertionError("A pass must not run without a published fence");
    }

    /** Writes another instance's lease, reading the board again when a renewal wrote first. */
    private void lease(WorkId work, String owner, long expiresAtMillis) {
        WorkId board = PassLocks.board(work);
        List<NewEntry> entry = List.of(this.codec.entry(MemoryId.PASS_LEASES,
                new BoardPassLocks.Lease(owner, expiresAtMillis)));
        while (true) {
            try {
                this.store.append(board, this.store.head(board), Producer.source("test"), entry);
                return;
            }
            catch (MemoryConflictException moved) {
                // A renewal wrote between the read and the write.
            }
        }
    }

    private static String eventually(BooleanSupplier condition) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                throw new IllegalStateException("never happened");
            }
            sleep(Duration.ofMillis(5));
        }
        return "happened";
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

    private static String sleep(Duration duration) {
        try {
            Thread.sleep(duration);
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
        return "slept";
    }

    /**
     * A store that fails, conflicts or pauses on cue: {@code failing} fails every call,
     * {@code renewalsFail} and {@code onRenewal} only the renewal thread's, and each count conflicts
     * that many appends.
     */
    private static final class FlakyStore implements MemoryStore {

        private final MemoryStore store;

        private volatile boolean failing;

        private volatile boolean renewalsFail;

        private volatile Runnable onRenewal;

        private volatile Runnable beforeFence;

        private final AtomicInteger conflicts = new AtomicInteger();

        private final AtomicInteger renewalConflicts = new AtomicInteger();

        FlakyStore(MemoryStore store) {
            this.store = store;
        }

        @Override
        public long head(WorkId work) {
            Runnable hook = this.onRenewal;
            if (hook != null && renewing()) {
                hook.run();
            }
            check();
            return this.store.head(work);
        }

        @Override
        public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries) {
            check();
            Runnable hook = this.beforeFence;
            if (hook != null && entries.getFirst().type().equals(BoardFence.TYPE)) {
                hook.run();
            }
            if (renewing() ? this.renewalConflicts.getAndUpdate(left -> Math.max(0, left - 1)) > 0
                    : this.conflicts.getAndUpdate(left -> Math.max(0, left - 1)) > 0) {
                throw new MemoryConflictException(work, expectedHead, expectedHead + 1);
            }
            return this.store.append(work, expectedHead, producer, entries);
        }

        @Override
        public MemoryEntry hide(WorkId work, long expectedHead, long sequence) {
            return this.store.hide(work, expectedHead, sequence);
        }

        @Override
        public List<MemoryEntry> history(WorkId work) {
            check();
            return this.store.history(work);
        }

        private void check() {
            if (this.failing || (this.renewalsFail && renewing())) {
                throw new IllegalStateException("store unreachable");
            }
        }

        private static boolean renewing() {
            return Thread.currentThread().getName().startsWith("factory-pass-lease-renewal");
        }
    }
}
