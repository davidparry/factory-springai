package com.davidparry.factory.domain.longterm;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.testsupport.MutableClock;

import static org.assertj.core.api.Assertions.assertThat;

/** What agents read from long-term memory. */
class LongTermMemoryTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final ContextId SEARCH = new ContextId("product:search");

    private static final LongTermReference ANSWERS = new LongTermReference("conventions",
            EnumSet.of(KnowledgeType.PROCEDURAL, KnowledgeType.SEMANTIC), 0.5, PropositionQuery.Order.IMPORTANCE, 5,
            true);

    private final MutableClock clock = new MutableClock(Instant.parse("2026-10-01T00:00:00Z"));

    private final InMemoryPropositionRepository repository = new InMemoryPropositionRepository();

    private final LongTermMemory longTerm = new LongTermMemory(this.repository, this.clock,
            new LongTermSettings(0.3, 0.2, 0.05, 0.8, 0.5, 2, 0.6, 3));

    @Test
    void eagerPropositionsComeFromTheRunsContextsWithinTheReferencesScope() {
        Proposition answer = save(BILLING, KnowledgeType.PROCEDURAL, "Q: currency? A: EUR", 1.0, 0.8);
        save(BILLING, KnowledgeType.EPISODIC, "Requirements REQ-1 were judged READY", 0.9, 0.5);
        save(BILLING, KnowledgeType.SEMANTIC, "Invoices may be monthly", 0.4, 0.9);
        Proposition other = save(SEARCH, KnowledgeType.PROCEDURAL, "Q: currency? A: USD", 1.0, 0.8);

        assertThat(this.longTerm.eager(ANSWERS, List.of(BILLING))).extracting(Proposition::text)
                .containsExactly("Q: currency? A: EUR");
        assertThat(this.longTerm.eager(ANSWERS, List.of(BILLING, SEARCH))).extracting(Proposition::id)
                .containsExactly(answer.id(), other.id());
        assertThat(this.longTerm.eager(ANSWERS, List.of())).isEmpty();
        assertThat(this.longTerm.eager(null, List.of(BILLING))).isEmpty();
        assertThat(this.longTerm.eager(new LongTermReference("search only", null, 0, PropositionQuery.Order.RECENCY,
                0, true), List.of(BILLING))).isEmpty();
    }

    @Test
    void shownPropositionsAreMarkedAccessed() {
        Proposition answer = save(BILLING, KnowledgeType.PROCEDURAL, "Q: currency? A: EUR", 1.0, 0.8);
        Proposition unseen = save(BILLING, KnowledgeType.PROCEDURAL, "Q: scope? A: billing", 1.0, 0.8);
        this.clock.advance(Duration.ofHours(2));

        this.longTerm.shown(List.of(answer.id()));
        this.longTerm.shown(List.of());

        assertThat(this.repository.findById(answer.id())).hasValueSatisfying(
                stored -> assertThat(stored.lastAccessed()).isEqualTo(this.clock.instant()));
        assertThat(this.repository.findById(unseen.id())).hasValueSatisfying(
                stored -> assertThat(stored.lastAccessed()).isBefore(this.clock.instant()));
    }

    @Test
    void aSearchStaysInTheReferencesScopeIsCappedAndMarksWhatItReturns() {
        save(BILLING, KnowledgeType.PROCEDURAL, "Q: retention? A: 90 days", 1.0, 0.8);
        save(BILLING, KnowledgeType.SEMANTIC, "Retention of invoices follows the tax rules", 0.9, 0.6);
        save(BILLING, KnowledgeType.SEMANTIC, "Logs have a retention of 30 days", 0.7, 0.5);
        save(BILLING, KnowledgeType.EPISODIC, "Retention was judged READY", 0.9, 0.9);
        Proposition stale = save(BILLING, KnowledgeType.PROCEDURAL, "Q: retention? A: forever", 1.0, 0.8);
        this.repository.save(stale.withStatus(PropositionStatus.STALE));
        this.clock.advance(Duration.ofMinutes(5));

        List<Proposition> found = this.longTerm.search(ANSWERS, List.of(BILLING), "retention");

        assertThat(found).hasSize(2).allSatisfy(proposition -> {
            assertThat(proposition.type()).isIn(KnowledgeType.PROCEDURAL, KnowledgeType.SEMANTIC);
            assertThat(proposition.status()).isEqualTo(PropositionStatus.ACTIVE);
            assertThat(this.repository.findById(proposition.id()).orElseThrow().lastAccessed())
                    .isEqualTo(this.clock.instant());
        });
        assertThat(this.longTerm.search(ANSWERS, List.of(SEARCH), "retention")).isEmpty();
    }

    private Proposition save(ContextId context, KnowledgeType type, String text, double confidence,
            double importance) {
        return this.repository.save(Proposition.stated(context, "s:" + text, text, type, confidence, importance, 0,
                false, null, "human:human", this.clock.instant()));
    }
}
