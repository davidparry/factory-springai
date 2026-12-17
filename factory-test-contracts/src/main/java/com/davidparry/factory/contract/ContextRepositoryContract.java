package com.davidparry.factory.contract;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.EntryRef;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * What every {@link ContextRepository} adapter must do: store a created context empty under a fresh
 * id and refuse an id that is taken, give back what was saved but no unsaved edit, add each new entry
 * once and in order without touching the bindings, keep the board entry each entry came from, keep
 * every concurrent addition, and keep a context
 * until it is deleted, or until an adapter with a window drops it as the least recently used. Each
 * adapter's test extends this class and supplies an empty repository through {@link #newRepository},
 * and an adapter with a window says how many contexts it holds through {@link #window}.
 */
public abstract class ContextRepositoryContract {

    protected static final ContextId BILLING = new ContextId("product:billing");

    private ContextRepository repository;

    /** A repository that holds no contexts. */
    protected abstract ContextRepository newRepository();

    /**
     * How many contexts the adapter keeps before it drops the one used least recently; empty for an
     * adapter that keeps every context until it is deleted.
     */
    protected OptionalInt window() {
        return OptionalInt.empty();
    }

    @BeforeEach
    void newRepositoryPerTest() {
        this.repository = newRepository();
    }

    @Test
    void aCreatedContextIsStoredEmptyUnderAFreshId() {
        MemoryContext first = this.repository.create();
        MemoryContext second = this.repository.create();

        assertThat(first.id()).isNotEqualTo(second.id());
        assertThat(this.repository.findById(first.id())).get()
                .satisfies(found -> assertThat(found.entries()).isEmpty());
    }

    @Test
    void aSavedContextComesBackWithItsEntriesAndBindings() {
        MemoryContext context = this.repository.createWithId(BILLING);
        context.add(answer("Q: currency? A: EUR"));
        context.bind("currency", answer("Q: currency? A: EUR"));

        this.repository.save(context);

        MemoryContext found = this.repository.findById(BILLING).orElseThrow();
        assertThat(found.entries()).extracting(ContextEntry::payload).containsExactly("Q: currency? A: EUR");
        assertThat(found.get("currency")).isPresent();
        assertThat(found.last(MemoryId.PRIOR_QA)).isPresent();
    }

    @Test
    void aContextSavedWithoutBeingCreatedIsStoredAndOneSavedEmptyKeepsNoEntries() {
        MemoryContext context = new MemoryContext(BILLING);
        context.add(answer("Q: currency? A: EUR"));

        this.repository.save(context);
        assertThat(this.repository.findById(BILLING).orElseThrow().entries()).extracting(ContextEntry::payload)
                .containsExactly("Q: currency? A: EUR");

        this.repository.save(new MemoryContext(BILLING));
        assertThat(this.repository.findById(BILLING).orElseThrow().entries()).isEmpty();
    }

    @Test
    void anEditCountsOnlyOnceItIsSaved() {
        this.repository.createWithId(BILLING);
        MemoryContext found = this.repository.findById(BILLING).orElseThrow();

        found.add(answer("Q: scope? A: invoices"));

        assertThat(this.repository.findById(BILLING).orElseThrow().entries()).isEmpty();
    }

    @Test
    void anIdThatIsTakenIsRefusedSoNoMemoryIsReplaced() {
        MemoryContext context = this.repository.createWithId(BILLING);
        context.add(answer("Q: currency? A: EUR"));
        this.repository.save(context);

        assertThatThrownBy(() -> this.repository.createWithId(BILLING)).isInstanceOf(IllegalStateException.class);
        assertThat(this.repository.findById(BILLING).orElseThrow().entries()).hasSize(1);
    }

    @Test
    void addedEntriesAreKeptOnceInOrderAndTheContextIsStoredForThem() {
        List<ContextEntry> learned = List.of(answer("Q: currency? A: EUR"), answer("Q: scope? A: invoices"),
                answer("Q: currency? A: EUR"));

        assertThat(this.repository.addEntries(BILLING, learned)).isEqualTo(2);
        assertThat(this.repository.addEntries(BILLING, learned)).as("repeating a completion adds nothing").isZero();

        assertThat(this.repository.findById(BILLING).orElseThrow().entries()).extracting(ContextEntry::payload)
                .containsExactly("Q: currency? A: EUR", "Q: scope? A: invoices");
    }

    @Test
    void addingNoEntriesAddsNothing() {
        this.repository.addEntries(BILLING, List.of(answer("Q: currency? A: EUR")));

        assertThat(this.repository.addEntries(BILLING, List.of())).isZero();
        assertThat(this.repository.findById(BILLING).orElseThrow().entries()).hasSize(1);
    }

    @Test
    void addedEntriesFollowTheSavedOnesAndLeaveTheBindingsAlone() {
        MemoryContext context = this.repository.createWithId(BILLING);
        context.add(answer("Q: currency? A: EUR"));
        context.bind("currency", answer("Q: currency? A: EUR"));
        this.repository.save(context);

        this.repository.addEntries(BILLING, List.of(answer("Q: currency? A: EUR"), answer("Q: scope? A: invoices")));

        MemoryContext found = this.repository.findById(BILLING).orElseThrow();
        assertThat(found.entries()).extracting(ContextEntry::payload)
                .containsExactly("Q: currency? A: EUR", "Q: scope? A: invoices");
        assertThat(found.get("currency")).isPresent();
    }

    @Test
    void anEntryKeepsTheBoardEntryItCameFromAndOneWithoutAnOriginStaysWithout() {
        ContextEntry promoted = answer("Q: currency? A: EUR").withOrigin(new EntryRef(new WorkId("REQ-1"), 7));
        ContextEntry written = answer("Q: scope? A: invoices");

        this.repository.addEntries(BILLING, List.of(promoted, written));
        assertThat(this.repository.findById(BILLING).orElseThrow().entries()).containsExactly(promoted, written);

        MemoryContext context = this.repository.findById(BILLING).orElseThrow();
        context.bind("currency", promoted);
        context.bind("scope", written);
        this.repository.save(context);

        MemoryContext found = this.repository.findById(BILLING).orElseThrow();
        assertThat(found.entries()).containsExactly(promoted, written);
        assertThat(found.get("currency")).contains(promoted);
        assertThat(found.get("scope")).contains(written);
    }

    @Test
    void concurrentAdditionsToOneContextAreAllKept() throws Exception {
        int writers = 4;
        int each = 10;
        ExecutorService pool = Executors.newFixedThreadPool(writers);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Integer>> added = new ArrayList<>();
            for (int writer = 0; writer < writers; writer++) {
                int id = writer;
                added.add(pool.submit(() -> {
                    start.await();
                    int count = 0;
                    for (int i = 0; i < each; i++) {
                        count += this.repository.addEntries(BILLING, List.of(answer("Q: w%d-%d? A: yes".formatted(id, i))));
                    }
                    return count;
                }));
            }
            start.countDown();
            for (Future<Integer> future : added) {
                assertThat(future.get(30, TimeUnit.SECONDS)).isEqualTo(each);
            }
        }
        finally {
            pool.shutdownNow();
        }

        assertThat(this.repository.findById(BILLING).orElseThrow().entries()).hasSize(writers * each);
    }

    @Test
    void contextsAreKeptUntilDeletedUnlessTheAdapterHasAWindowWhichDropsTheLeastRecentlyUsed() {
        int held = window().orElse(3);
        for (int i = 0; i < held; i++) {
            this.repository.createWithId(numbered(i));
        }
        this.repository.findById(numbered(0));

        this.repository.createWithId(numbered(held));

        assertThat(this.repository.findById(numbered(held))).isPresent();
        assertThat(this.repository.findById(numbered(0))).as("used since it was created").isPresent();
        assertThat(this.repository.findById(numbered(1)).isPresent())
                .as("the context used least recently is kept unless the adapter has a window")
                .isEqualTo(window().isEmpty());
    }

    @Test
    void aDeletedContextIsGoneAndDeletingAgainDoesNothing() {
        MemoryContext context = this.repository.createWithId(BILLING);

        this.repository.delete(context);
        this.repository.delete(context);

        assertThat(this.repository.findById(BILLING)).isEmpty();
    }

    /** A person's answer, {@code text}, as an entry of the {@link MemoryId#PRIOR_QA} slice. */
    protected static ContextEntry answer(String text) {
        return new ContextEntry(MemoryId.PRIOR_QA, "String", text, "human:human", 0);
    }

    private static ContextId numbered(int i) {
        return new ContextId("product:" + i);
    }
}
