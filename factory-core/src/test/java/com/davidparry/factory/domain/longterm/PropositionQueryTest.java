package com.davidparry.factory.domain.longterm;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.ContextId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class PropositionQueryTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final ContextId SEARCH = new ContextId("product:search");

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    @Test
    void aQueryIsAlwaysScopedToAContextAndDefaultsToActivePropositionsOfEveryType() {
        assertThatNullPointerException().isThrownBy(() -> PropositionQuery.forContext(null));

        PropositionQuery query = PropositionQuery.forContext(BILLING);

        assertThat(query.types()).containsExactlyInAnyOrder(KnowledgeType.values());
        assertThat(query.statuses()).containsExactly(PropositionStatus.ACTIVE);
        assertThat(query.matches(proposition(1, BILLING, KnowledgeType.SEMANTIC, 0.9, 0.5, "x"), NOW)).isTrue();
        assertThat(query.matches(proposition(2, SEARCH, KnowledgeType.SEMANTIC, 0.9, 0.5, "x"), NOW)).isFalse();
        assertThat(query.matches(proposition(3, BILLING, KnowledgeType.SEMANTIC, 0.9, 0.5, "x")
                .withStatus(PropositionStatus.SUPERSEDED), NOW)).isFalse();
    }

    @Test
    void filtersApplyToTypeLevelImportanceTextAndConfidenceAfterFading() {
        Proposition fading = Proposition.stated(BILLING, "readiness:w1", "Requirements w1 were judged READY.",
                KnowledgeType.EPISODIC, 0.8, 0.5, 0.05, false, null, "agent:readiness", NOW);
        PropositionQuery query = PropositionQuery.forContext(BILLING).withMinEffectiveConfidence(0.5);

        assertThat(query.matches(fading, NOW)).isTrue();
        assertThat(query.matches(fading, NOW.plus(Duration.ofDays(7)))).as("0.8 has faded to about 0.4").isFalse();
        assertThat(query.withTypes(EnumSet.of(KnowledgeType.SEMANTIC)).matches(fading, NOW)).isFalse();
        assertThat(query.withLevels(1, 3).matches(fading, NOW)).isFalse();
        assertThat(query.withMinImportance(0.6).matches(fading, NOW)).isFalse();
        assertThat(query.withText("judged ready").matches(fading, NOW)).isTrue();
        assertThat(query.withText("refunds").matches(fading, NOW)).isFalse();
        assertThat(query.withText("w1").matches(fading, NOW)).as("a short text is looked for whole").isTrue();
    }

    @Test
    void narrowingNeverWidensTheScope() {
        PropositionQuery scope = PropositionQuery.forContext(BILLING)
                .withTypes(EnumSet.of(KnowledgeType.SEMANTIC, KnowledgeType.PROCEDURAL))
                .withMinEffectiveConfidence(0.5)
                .withLimit(5);
        PropositionQuery wide = new PropositionQuery(SEARCH, EnumSet.allOf(KnowledgeType.class),
                EnumSet.of(PropositionStatus.ACTIVE, PropositionStatus.STALE), 0, Integer.MAX_VALUE, 0, 0, "retention",
                PropositionQuery.Order.RECENCY, 50);

        PropositionQuery narrowed = scope.narrowedBy(wide);

        assertThat(narrowed.contextId()).isEqualTo(BILLING);
        assertThat(narrowed.types()).containsExactlyInAnyOrder(KnowledgeType.SEMANTIC, KnowledgeType.PROCEDURAL);
        assertThat(narrowed.statuses()).containsExactly(PropositionStatus.ACTIVE);
        assertThat(narrowed.minEffectiveConfidence()).isEqualTo(0.5);
        assertThat(narrowed.limit()).isEqualTo(5);
        assertThat(narrowed.text()).isEqualTo("retention");
        assertThat(narrowed.orderBy()).isEqualTo(PropositionQuery.Order.RECENCY);
        assertThatIllegalArgumentException()
                .isThrownBy(() -> scope.narrowedBy(PropositionQuery.forContext(BILLING)
                        .withTypes(EnumSet.of(KnowledgeType.EPISODIC))))
                .withMessageContaining("match nothing");
    }

    @Test
    void selectionRanksTextHitsFirstThenTheOrderThenTheId() {
        Proposition low = proposition(1, BILLING, KnowledgeType.SEMANTIC, 0.6, 0.2, "retention is 90 days");
        Proposition high = proposition(2, BILLING, KnowledgeType.SEMANTIC, 0.9, 0.9, "retention period is 90 days");
        Proposition tie = proposition(3, BILLING, KnowledgeType.SEMANTIC, 0.9, 0.9, "currency is EUR");
        List<Proposition> all = List.of(tie, low, high);

        assertThat(PropositionQuery.forContext(BILLING).orderedBy(PropositionQuery.Order.IMPORTANCE).select(all, NOW))
                .extracting(Proposition::subject).containsExactly("s2", "s3", "s1");
        assertThat(PropositionQuery.forContext(BILLING).withText("retention period").select(all, NOW))
                .as("two words hit before one").extracting(Proposition::subject).containsExactly("s2", "s1");
        assertThat(PropositionQuery.forContext(BILLING).withLimit(1).select(all, NOW))
                .extracting(Proposition::subject).containsExactly("s2");
    }

    private static Proposition proposition(int id, ContextId context, KnowledgeType type, double confidence,
            double importance, String text) {
        return Proposition.stated(context, "s" + id, text, type, confidence, importance, 0, false, null,
                "agent:readiness", NOW).withId(java.util.UUID.fromString("00000000-0000-0000-0000-%012d".formatted(id)));
    }
}
