package com.davidparry.factory.domain.run;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.longterm.AdmissionGates;
import com.davidparry.factory.domain.longterm.AnswerProposer;
import com.davidparry.factory.domain.longterm.ConsolidationPass;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.memory.BoardCompactor;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.DecisionProposer;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.MutableClock;

import static org.assertj.core.api.Assertions.assertThat;

/** What a completed run leaves in long-term memory. */
class LongTermRunMemoryTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final ContextId SEARCH = new ContextId("product:search");

    private final MutableClock clock = new MutableClock(Instant.parse("2026-10-01T00:00:00Z"));

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(this.clock);

    private final JsonMemoryCodec codec = JsonFixtures.codec();

    private final InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();

    private final LongTermSettings settings = LongTermSettings.defaults();

    private final List<String> locks = new ArrayList<>();

    private final LongTermRunMemory runMemory = new LongTermRunMemory(this.propositions,
            List.of(new AnswerProposer(this.settings), new DecisionProposer(this.settings)),
            new AdmissionGates(this.propositions, this.settings), new ConsolidationPass(this.propositions, this.settings),
            (context, work) -> {
                this.locks.add("lock %s with %d".formatted(context.value(), active(context).size()));
                work.run();
                this.locks.add("unlock %s with %d".formatted(context.value(), active(context).size()));
            }, this.settings, this.clock);

    /**
     * {@link LongTermRunMemory} teaches each of the run's contexts in turn, and writes a context's
     * propositions while it holds that context's lock.
     */
    @Test
    void eachContextLearnsUnderItsOwnLock() {
        RunBoard board = board("REQ-1");
        board.appendAtHead(Producer.human(), List.of(qa("Q: currency? A: EUR")));

        this.runMemory.completed(board, List.of(BILLING, SEARCH));

        assertThat(this.locks).containsExactly("lock product:billing with 0", "unlock product:billing with 1",
                "lock product:search with 0", "unlock product:search with 1");
    }

    /**
     * {@link AnswerProposer} turns an answer a person gave into a pinned procedural proposition, with full
     * confidence, a {@code qa:} subject and the entry as its source, and proposes nothing for an answer
     * copied from a context or an entry an agent wrote.
     */
    @Test
    void answersPeopleGaveBecomePinnedProceduralKnowledgeButCopiesAndAgentEntriesDoNot() {
        RunBoard board = board("REQ-1");
        board.appendAtHead(ContextRunMemory.producerFor(BILLING), List.of(qa("Q: currency? A: EUR")));
        board.appendAtHead(Producer.human(), List.of(qa("Q: Retention period?  A: 90 days")));
        board.appendAtHead(Producer.agent("clarification"), List.of(qa("Q: refunds? (open)")));

        this.runMemory.completed(board, List.of(BILLING));

        assertThat(active(BILLING)).singleElement().satisfies(answer -> {
            assertThat(answer.type()).isEqualTo(KnowledgeType.PROCEDURAL);
            assertThat(answer.pinned()).isTrue();
            assertThat(answer.confidence()).isEqualTo(1.0);
            assertThat(answer.importance()).isEqualTo(this.settings.answerImportance());
            assertThat(answer.subject()).isEqualTo("qa:retention period");
            assertThat(answer.text()).isEqualTo("Q: Retention period?  A: 90 days");
            assertThat(answer.sources()).containsExactly(new SourceRef(board.work(), 2));
            assertThat(answer.producer()).isEqualTo("human:human");
        });
    }

    @Test
    void aHiddenHumanAnswerIsStillProposedAndASummaryIsNot() {
        RunBoard board = board("REQ-1");
        board.appendAtHead(Producer.human(), List.of(qa("Q: currency? A: EUR")));
        this.memory.hide(board.work(), this.memory.head(board.work()), 1);
        board.appendAtHead(BoardCompactor.PRODUCER, List.of(
                new NewEntry(MemoryId.PRIOR_QA, BoardCompactor.SUMMARY_TYPE, "Compacted 1 earlier prior-qa entries.")));

        this.runMemory.completed(board, List.of(BILLING));

        assertThat(active(BILLING)).extracting(Proposition::text).containsExactly("Q: currency? A: EUR");
    }

    /**
     * {@link DecisionProposer} turns only the newest readiness verdict into an episodic proposition that
     * fades; twenty days later the sweep marks it stale and keeps it.
     */
    @Test
    void theNewestVerdictBecomesAFadingEpisodicPropositionThatTheSweepMarksStaleButKeeps() {
        RunBoard board = board("REQ-1");
        verdict(board, ReadinessStatus.NEEDS_CLARIFICATION, 0.7, List.of("retention period"));
        verdict(board, ReadinessStatus.READY, 0.9, List.of());

        this.runMemory.completed(board, List.of(BILLING));

        Proposition decision = active(BILLING).getFirst();
        assertThat(active(BILLING)).hasSize(1);
        assertThat(decision.type()).isEqualTo(KnowledgeType.EPISODIC);
        assertThat(decision.text()).isEqualTo("Requirements REQ-1 were judged READY with confidence 0.90.");
        assertThat(decision.decay()).isEqualTo(this.settings.decisionDecay());
        assertThat(decision.pinned()).isFalse();
        assertThat(decision.sources()).containsExactly(new SourceRef(board.work(), 2));

        this.clock.advance(Duration.ofDays(20));
        assertThat(this.runMemory.sweep(BILLING, this.clock.instant())).isEqualTo(1);
        assertThat(this.propositions.findById(decision.id())).hasValueSatisfying(
                stale -> assertThat(stale.status()).isEqualTo(PropositionStatus.STALE));
        assertThat(this.runMemory.sweep(BILLING, this.clock.instant())).isZero();
    }

    @Test
    void promotingARunTwiceCountsOnceButTheSameAnswerInAnotherWorkReinforcesIt() {
        RunBoard first = board("REQ-1");
        first.appendAtHead(Producer.human(), List.of(qa("Q: currency? A: EUR")));
        this.runMemory.completed(first, List.of(BILLING));
        this.runMemory.completed(first, List.of(BILLING));
        assertThat(active(BILLING)).singleElement()
                .satisfies(answer -> assertThat(answer.reinforceCount()).isZero());

        RunBoard second = board("REQ-2");
        second.appendAtHead(Producer.human(), List.of(qa("Q: currency? A: EUR")));
        this.runMemory.completed(second, List.of(BILLING));

        assertThat(active(BILLING)).singleElement().satisfies(answer -> {
            assertThat(answer.reinforceCount()).isEqualTo(1);
            assertThat(answer.sources()).containsExactly(new SourceRef(first.work(), 1),
                    new SourceRef(second.work(), 1));
        });
    }

    @Test
    void aNewAnswerToTheSameQuestionSupersedesTheOldOneWhichIsKept() {
        RunBoard first = board("REQ-1");
        first.appendAtHead(Producer.human(), List.of(qa("Q: currency? A: USD")));
        this.runMemory.completed(first, List.of(BILLING));
        RunBoard second = board("REQ-2");
        second.appendAtHead(Producer.human(), List.of(qa("Q: Currency? A: EUR")));
        this.runMemory.completed(second, List.of(BILLING));

        assertThat(active(BILLING)).extracting(Proposition::text).containsExactly("Q: Currency? A: EUR");
        assertThat(this.propositions.findBySubject(BILLING, "qa:currency")).extracting(Proposition::status)
                .containsExactlyInAnyOrder(PropositionStatus.SUPERSEDED, PropositionStatus.ACTIVE);
    }

    @Test
    void anUnsureVerdictIsNotStoredAndOnlyTheRunsContextsLearn() {
        RunBoard board = board("REQ-1");
        verdict(board, ReadinessStatus.NEEDS_CLARIFICATION, 0.2, List.of("scope"));
        board.appendAtHead(Producer.human(), List.of(qa("Q: scope? A: billing only")));

        this.runMemory.completed(board, List.of(BILLING));

        assertThat(active(BILLING)).extracting(Proposition::type).containsExactly(KnowledgeType.PROCEDURAL);
        assertThat(active(SEARCH)).isEmpty();
    }

    private List<Proposition> active(ContextId context) {
        return this.propositions.query(PropositionQuery.forContext(context), this.clock.instant());
    }

    private RunBoard board(String work) {
        return new RunBoard(this.memory, this.codec, new WorkId(work));
    }

    private static NewEntry qa(String text) {
        return new NewEntry(MemoryId.PRIOR_QA, "String", text);
    }

    private void verdict(RunBoard board, ReadinessStatus status, double confidence, List<String> missing) {
        board.appendAtHead(Producer.agent("readiness"), List.of(this.codec.entry(MemoryId.DECISIONS,
                new ReadinessVerdict(status, confidence, missing, List.of(), "rationale"))));
    }
}
