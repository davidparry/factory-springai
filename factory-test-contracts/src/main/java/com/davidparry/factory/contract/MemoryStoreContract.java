package com.davidparry.factory.contract;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.HumanLinks;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * What every {@link MemoryStore} adapter must do: number each work's entries from 1 and stamp them
 * with the store's clock, keep a slice's older entries when its newest wins, hide an entry from
 * every read but history, refuse an append or a hide at a stale head with a
 * {@link MemoryConflictException} and write nothing, keep each work's board apart, and lose nothing
 * to concurrent writers that retry. Each adapter's test extends this class and supplies an empty
 * store through {@link #newStore}, so the in-memory board and every backend's cannot drift apart.
 */
public abstract class MemoryStoreContract {

    protected static final Instant NOW = Instant.parse("2026-10-29T12:00:00Z");

    protected static final WorkId WORK = new WorkId("work-1");

    protected static final Producer READINESS = Producer.agent("readiness");

    private MemoryStore store;

    /** An empty store whose entries carry the time from {@code clock}. */
    protected abstract MemoryStore newStore(Clock clock);

    @BeforeEach
    void newBoard() {
        this.store = newStore(Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void aBoardNobodyHasWrittenToIsEmpty() {
        assertThat(this.store.head(WORK)).isZero();
        assertThat(this.store.history(WORK)).isEmpty();
        assertThat(this.store.visible(WORK, MemoryId.DECISIONS)).isEmpty();
        assertThat(this.store.latest(WORK, MemoryId.DECISIONS)).isEmpty();
    }

    @Test
    void everyEntryCarriesItsSequenceProducerTypeAndTime() {
        List<MemoryEntry> appended = this.store.append(WORK, 0, READINESS,
                List.of(decision("first"), new NewEntry(MemoryId.PRIOR_QA, "String", "Q: scope? A: billing only")));

        assertThat(appended).extracting(MemoryEntry::sequence).containsExactly(1L, 2L);
        assertThat(appended).allSatisfy(entry -> {
            assertThat(entry.work()).isEqualTo(WORK);
            assertThat(entry.producer()).isEqualTo(READINESS);
            assertThat(entry.recordedAt()).isEqualTo(NOW);
            assertThat(entry.hidden()).isFalse();
        });
        assertThat(appended).extracting(MemoryEntry::slice).containsExactly(MemoryId.DECISIONS, MemoryId.PRIOR_QA);
        assertThat(appended).extracting(MemoryEntry::type).containsExactly("Verdict", "String");
        assertThat(this.store.head(WORK)).isEqualTo(2);
        assertThat(this.store.history(WORK)).isEqualTo(appended);
    }

    @Test
    void writingASliceAgainKeepsTheOldEntryAndTheNewestWins() {
        this.store.append(WORK, 0, READINESS, List.of(decision("first")));
        this.store.append(WORK, 1, READINESS, List.of(decision("second")));

        assertThat(this.store.latest(WORK, MemoryId.DECISIONS)).map(MemoryEntry::payload).contains("second");
        assertThat(this.store.visible(WORK, MemoryId.DECISIONS)).extracting(MemoryEntry::payload)
                .containsExactly("first", "second");
        assertThat(this.store.history(WORK)).hasSize(2);
    }

    @Test
    void aHiddenEntryLeavesEveryReadButStaysInHistory() {
        this.store.append(WORK, 0, READINESS, List.of(decision("first"), decision("second")));

        MemoryEntry hidden = this.store.hide(WORK, 2, 2);

        assertThat(hidden.hidden()).isTrue();
        assertThat(hidden.payload()).isEqualTo("second");
        assertThat(this.store.head(WORK)).isEqualTo(3);
        assertThat(this.store.latest(WORK, MemoryId.DECISIONS)).map(MemoryEntry::payload).contains("first");
        assertThat(this.store.visible(WORK, MemoryId.DECISIONS)).extracting(MemoryEntry::payload)
                .containsExactly("first");
        assertThat(this.store.history(WORK)).extracting(MemoryEntry::hidden).containsExactly(false, true);
    }

    @Test
    void hidingAnEntryTwiceChangesNothing() {
        this.store.append(WORK, 0, READINESS, List.of(decision("first")));
        this.store.hide(WORK, 1, 1);

        MemoryEntry again = this.store.hide(WORK, 2, 1);

        assertThat(again.hidden()).isTrue();
        assertThat(this.store.head(WORK)).isEqualTo(2);
    }

    @Test
    void hidingAnEntryTheBoardDoesNotHaveFails() {
        this.store.append(WORK, 0, READINESS, List.of(decision("first")));

        assertThatIllegalArgumentException().isThrownBy(() -> this.store.hide(WORK, 1, 7))
                .withMessageContaining("7");
        assertThat(this.store.head(WORK)).isEqualTo(1);
    }

    @Test
    void anAppendAtAStaleHeadIsRefusedAndWritesNothing() {
        this.store.append(WORK, 0, READINESS, List.of(decision("first")));
        Producer late = Producer.agent("design");

        assertThatThrownBy(() -> this.store.append(WORK, 0, late, List.of(decision("stale"), decision("staler"))))
                .isInstanceOfSatisfying(MemoryConflictException.class, conflict -> {
                    assertThat(conflict.work()).isEqualTo(WORK);
                    assertThat(conflict.expectedHead()).isZero();
                    assertThat(conflict.actualHead()).isEqualTo(1);
                    assertThat(conflict.producer()).contains(late);
                });
        assertThat(this.store.head(WORK)).isEqualTo(1);
        assertThat(this.store.history(WORK)).extracting(MemoryEntry::payload).containsExactly("first");
    }

    @Test
    void anAppendBeforeTheFirstPositionIsRefused() {
        assertThatThrownBy(() -> this.store.append(WORK, -1, READINESS, List.of(decision("early"))))
                .isInstanceOfSatisfying(MemoryConflictException.class, conflict -> {
                    assertThat(conflict.expectedHead()).isEqualTo(-1);
                    assertThat(conflict.actualHead()).isZero();
                    assertThat(conflict.producer()).contains(READINESS);
                });
        assertThat(this.store.history(WORK)).isEmpty();
    }

    @Test
    void aHideAtAStaleHeadIsRefusedAndHidesNothing() {
        this.store.append(WORK, 0, READINESS, List.of(decision("first")));
        this.store.append(WORK, 1, READINESS, List.of(decision("second")));

        assertThatThrownBy(() -> this.store.hide(WORK, 1, 1))
                .isInstanceOfSatisfying(MemoryConflictException.class, conflict -> {
                    assertThat(conflict.actualHead()).isEqualTo(2);
                    assertThat(conflict.producer()).isEmpty();
                });
        assertThat(this.store.visible(WORK, MemoryId.DECISIONS)).hasSize(2);
    }

    @Test
    void anAppendNeedsAtLeastOneEntry() {
        assertThatIllegalArgumentException().isThrownBy(() -> this.store.append(WORK, 0, READINESS, List.of()));
        assertThat(this.store.head(WORK)).isZero();
    }

    @Test
    void oneWorksEntriesAreInvisibleToAnother() {
        WorkId other = new WorkId("work-2");
        this.store.append(WORK, 0, READINESS, List.of(decision("mine")));

        assertThat(this.store.head(other)).isZero();
        assertThat(this.store.history(other)).isEmpty();
        assertThat(this.store.latest(other, MemoryId.DECISIONS)).isEmpty();

        this.store.append(other, 0, READINESS, List.of(decision("theirs")));
        assertThat(this.store.latest(WORK, MemoryId.DECISIONS)).map(MemoryEntry::payload).contains("mine");
    }

    @Test
    void aLinksIndexWorkIsNamedForItsTokensHashAndOnlyOneWriterStartsIt() {
        WorkId link = HumanLinks.work("0123456789abcdef".repeat(4));
        Producer links = Producer.source("human-links");
        this.store.append(link, 0, links, List.of(new NewEntry(HumanLinks.LINK, "LinkTarget",
                "{\"work\":\"work-1\",\"request\":\"request-1\"}")));

        assertThatThrownBy(() -> this.store.append(link, 0, links, List.of(new NewEntry(HumanLinks.LINK, "LinkTarget",
                "{\"work\":\"work-2\",\"request\":\"request-2\"}")))).isInstanceOf(MemoryConflictException.class);
        assertThat(link.value()).hasSize(75);
        assertThat(this.store.visible(link, HumanLinks.LINK)).singleElement().extracting(MemoryEntry::payload)
                .isEqualTo("{\"work\":\"work-1\",\"request\":\"request-1\"}");
        assertThat(this.store.head(WORK)).isZero();
    }

    @Test
    void aReadIsASnapshotThatLaterWritesDoNotChange() {
        this.store.append(WORK, 0, READINESS, List.of(decision("first")));
        List<MemoryEntry> before = this.store.history(WORK);

        this.store.append(WORK, 1, READINESS, List.of(decision("second")));

        assertThat(before).hasSize(1);
    }

    @Test
    void concurrentWritersThatRetryOnConflictLoseNothing() throws Exception {
        int writers = 8;
        int appendsEach = 25;
        // Every writer reads the head before any of them appends, so all but one of the first
        // appends conflict and are retried, however the threads are scheduled.
        CyclicBarrier headsRead = new CyclicBarrier(writers);
        List<Callable<Void>> tasks = new ArrayList<>();
        for (int w = 0; w < writers; w++) {
            Producer producer = Producer.agent("writer-" + w);
            tasks.add(() -> {
                for (int i = 0; i < appendsEach; i++) {
                    long head = this.store.head(WORK);
                    if (i == 0) {
                        headsRead.await(30, TimeUnit.SECONDS);
                    }
                    appendRetryingOnConflict(producer, decision(producer.name() + "-" + i), head);
                }
                return null;
            });
        }
        ExecutorService pool = Executors.newFixedThreadPool(writers);
        try {
            List<Future<Void>> running = tasks.stream().map(pool::submit).toList();
            for (Future<Void> task : running) {
                task.get(30, TimeUnit.SECONDS);
            }
        }
        finally {
            pool.shutdownNow();
        }

        List<MemoryEntry> history = this.store.history(WORK);
        assertThat(history).hasSize(writers * appendsEach);
        assertThat(history).extracting(MemoryEntry::payload).doesNotHaveDuplicates();
        assertThat(history).extracting(MemoryEntry::sequence).isSorted().doesNotHaveDuplicates();
        assertThat(this.store.head(WORK)).isEqualTo(writers * appendsEach);
    }

    private void appendRetryingOnConflict(Producer producer, NewEntry entry, long head) {
        long expected = head;
        while (true) {
            try {
                this.store.append(WORK, expected, producer, List.of(entry));
                return;
            }
            catch (MemoryConflictException ex) {
                Thread.onSpinWait();
                expected = this.store.head(WORK);
            }
        }
    }

    private static NewEntry decision(String payload) {
        return new NewEntry(MemoryId.DECISIONS, "Verdict", payload);
    }
}
