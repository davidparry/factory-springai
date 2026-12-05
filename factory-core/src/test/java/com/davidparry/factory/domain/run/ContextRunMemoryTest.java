package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryContextRepository;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.memory.BoardCompactor;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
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

    private final ContextRunMemory runMemory = new ContextRunMemory(this.contexts, this.clock,
            List.of(MemoryId.PRIOR_QA));

    @Test
    void aContextIsCopiedOntoTheBoardOnceUnderItsOwnProducer() {
        MemoryContext billing = this.contexts.createWithId(BILLING);
        billing.add(new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR", "human:human", 0));
        this.contexts.save(billing);
        RunBoard board = board("REQ-1");

        this.runMemory.started(board, List.of(BILLING));
        this.runMemory.started(board, List.of(BILLING));

        List<MemoryEntry> copied = this.memory.history(board.work());
        assertThat(copied).hasSize(1);
        assertThat(copied.getFirst().producer().toString()).isEqualTo("source:context:product:billing");
        assertThat(copied.getFirst().payload()).isEqualTo("Q: currency? A: EUR");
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

        MemoryContext billing = this.contexts.findById(BILLING).orElseThrow();
        assertThat(billing.entries()).extracting(ContextEntry::payload).containsExactly("Q: retention? A: 90 days");
        assertThat(billing.entries().getFirst().producer()).isEqualTo("human:human");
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

        new ContextRunMemory(this.contexts, this.clock, List.of()).completed(board, List.of(BILLING));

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
