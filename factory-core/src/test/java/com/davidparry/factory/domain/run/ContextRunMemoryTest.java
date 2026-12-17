package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryContextRepository;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.BoardCompactor;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextLineage;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.EntryRef;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class ContextRunMemoryTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private final Clock clock = Clock.fixed(Instant.parse("2026-10-29T12:00:00Z"), ZoneOffset.UTC);

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(this.clock);

    private final InMemoryContextRepository contexts = new InMemoryContextRepository();

    private final List<ContextId> locked = new ArrayList<>();

    private final ContextLocks locks = (context, work) -> {
        this.locked.add(context);
        work.run();
    };

    private final ContextRunMemory runMemory = new ContextRunMemory(this.contexts, this.locks, this.clock,
            List.of(MemoryId.PRIOR_QA), CopyPolicy.everyEntry());

    @Test
    void aContextIsCopiedOntoTheBoardOnceUnderItsOwnProducerWithItsLineageInTheSameAppend() {
        MemoryContext billing = this.contexts.createWithId(BILLING);
        billing.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR", "human:human", 7,
                new EntryRef(new WorkId("REQ-0"), 4)));
        billing.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: scope? A: invoices", "human:ada", 9));
        this.contexts.save(billing);
        List<Integer> appends = new ArrayList<>();
        InMemoryMemoryStore counting = new InMemoryMemoryStore(this.clock) {
            @Override
            public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries) {
                appends.add(entries.size());
                return super.append(work, expectedHead, producer, entries);
            }
        };
        RunBoard board = new RunBoard(counting, JsonFixtures.codec(), new WorkId("REQ-1"));

        this.runMemory.started(board, List.of(BILLING));
        this.runMemory.started(board, List.of(BILLING));

        List<MemoryEntry> copied = counting.history(board.work());
        assertThat(appends).as("the copies and their lineage in one append").containsExactly(3);
        assertThat(copied).extracting(MemoryEntry::slice).containsExactly(MemoryId.PRIOR_QA, MemoryId.PRIOR_QA,
                MemoryId.CONTEXT_LINEAGE);
        assertThat(copied).extracting(entry -> entry.producer().toString()).containsOnly("source:context:product:billing");
        assertThat(copied.getFirst().payload()).isEqualTo("Q: currency? A: EUR");
        assertThat(JsonFixtures.codec().decode(copied.getLast(), ContextLineage.class)).isEqualTo(new ContextLineage(
                "product:billing", List.of(new ContextLineage.Copy("human:human", 7, "REQ-0", 4),
                        new ContextLineage.Copy("human:ada", 9, null, 0))));
    }

    /**
     * Copying each entry once leaves out what an earlier context holds, a context with nothing else
     * is not copied at all, and a start tried again after it copied the first context still counts
     * what that context holds.
     */
    @Test
    void anEntryTwoContextsHoldIsCopiedOnceFromTheFirstEvenWhenTheStartIsTriedAgain() {
        ContextId ledger = new ContextId("project:ledger");
        ContextId same = new ContextId("project:same");
        ContextEntry answer = new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR", "human:alex", 7,
                new EntryRef(new WorkId("REQ-0"), 4));
        MemoryContext billing = this.contexts.createWithId(BILLING);
        billing.add(answer);
        this.contexts.save(billing);
        MemoryContext shared = this.contexts.createWithId(ledger);
        shared.add(answer);
        shared.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: scope? A: invoices", "human:ada", 9));
        this.contexts.save(shared);
        MemoryContext repeated = this.contexts.createWithId(same);
        repeated.add(answer);
        this.contexts.save(repeated);
        ContextRunMemory once = new ContextRunMemory(this.contexts, this.locks, this.clock, List.of(MemoryId.PRIOR_QA),
                CopyPolicy.once());
        RunBoard first = board("REQ-1");
        RunBoard retried = board("REQ-2");
        retried.copyContext(ContextRunMemory.producerFor(BILLING), BILLING, List.of(answer));

        once.started(first, List.of(BILLING, ledger, same));
        once.started(retried, List.of(BILLING, ledger, same));

        assertThat(this.memory.history(first.work())).filteredOn(entry -> entry.slice().equals(MemoryId.PRIOR_QA))
                .extracting(MemoryEntry::payload).containsExactly("Q: currency? A: EUR", "Q: scope? A: invoices");
        assertThat(this.memory.history(retried.work())).filteredOn(entry -> entry.slice().equals(MemoryId.PRIOR_QA))
                .extracting(MemoryEntry::payload).containsExactly("Q: currency? A: EUR", "Q: scope? A: invoices");
        assertThat(first.hasEntriesFrom(ContextRunMemory.producerFor(same))).as("nothing of its own to copy").isFalse();
    }

    @Test
    void completionPromotesWhatTheRunLearnedButNotWhatItWasGiven() {
        RunBoard board = board("REQ-1");
        board.appendAtHead(ContextRunMemory.producerFor(BILLING),
                List.of(new NewEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR")));
        board.appendAtHead(Producer.human(), List.of(new NewEntry(MemoryId.PRIOR_QA, "String", "Q: retention? A: 90 days"),
                new NewEntry(MemoryId.DECISIONS, "ReadinessVerdict", "{\"status\":\"READY\"}")));

        this.runMemory.completed(board, List.of(BILLING));
        this.runMemory.completed(board, List.of(BILLING));

        assertThat(this.locked).as("each addition holds the context's lock").containsExactly(BILLING, BILLING);
        MemoryContext billing = this.contexts.findById(BILLING).orElseThrow();
        assertThat(billing.entries()).extracting(ContextEntry::payload).containsExactly("Q: retention? A: 90 days");
        assertThat(billing.entries().getFirst().producer()).isEqualTo("human:human");
        assertThat(billing.entries().getFirst().origin()).as("the board entry it was")
                .isEqualTo(new EntryRef(board.work(), 2));
    }

    @Test
    void hiddenPriorQaIsStillPromotedAndSummariesAreNot() {
        RunBoard board = board("REQ-1");
        board.appendAtHead(Producer.human(), List.of(new NewEntry(MemoryId.PRIOR_QA, "String", "Q: old? A: 1")));
        board.appendAtHead(Producer.human(), List.of(new NewEntry(MemoryId.PRIOR_QA, "String", "Q: new? A: 2")));
        this.memory.hide(board.work(), this.memory.head(board.work()), 1);
        board.appendAtHead(BoardCompactor.PRODUCER, List.of(new NewEntry(MemoryId.PRIOR_QA, BoardCompactor.SUMMARY_TYPE,
                "Compacted 1 earlier prior-qa entries.")));

        this.runMemory.completed(board, List.of(BILLING));

        assertThat(this.contexts.findById(BILLING).orElseThrow().entries()).extracting(ContextEntry::payload)
                .containsExactly("Q: old? A: 1", "Q: new? A: 2");
    }

    @Test
    void aRunWithoutContextsTouchesNoMemory() {
        RunBoard board = board("REQ-1");
        board.appendAtHead(Producer.human(), List.of(new NewEntry(MemoryId.PRIOR_QA, "String", "Q: a? A: b")));

        this.runMemory.started(board, List.of());
        this.runMemory.completed(board, List.of());

        assertThat(this.memory.history(board.work())).hasSize(1);
        assertThat(this.contexts.findById(BILLING)).isEmpty();
    }

    @Test
    void withNoSlicesToPromoteACompletedRunTeachesItsContextsNothing() {
        RunBoard board = board("REQ-1");
        board.appendAtHead(Producer.human(), List.of(new NewEntry(MemoryId.PRIOR_QA, "String", "Q: a? A: b")));

        new ContextRunMemory(this.contexts, this.locks, this.clock, List.of(), CopyPolicy.everyEntry())
                .completed(board, List.of(BILLING));

        assertThat(this.contexts.findById(BILLING)).isEmpty();
    }

    @Test
    void onlyAContextsOwnProducerMarksACopy() {
        assertThat(ContextRunMemory.isCopy(ContextRunMemory.producerFor(BILLING))).isTrue();
        assertThat(ContextRunMemory.isCopy(Producer.source("requirements-fetcher"))).isFalse();
        assertThat(ContextRunMemory.isCopy(Producer.human())).isFalse();
    }

    private RunBoard board(String work) {
        return new RunBoard(this.memory, JsonFixtures.codec(), new WorkId(work));
    }
}
