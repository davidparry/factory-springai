package com.davidparry.factory.domain.longterm;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

class PropositionTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    @Test
    void effectiveConfidenceFadesFromTheLastRevisionAtDicesRate() {
        Proposition decision = decision(0.8, 0.05);

        assertThat(decision.effectiveConfidence(NOW)).isEqualTo(0.8);
        assertThat(decision.effectiveConfidence(NOW.plus(Duration.ofDays(7))))
                .isCloseTo(0.8 * Math.exp(-0.05 * Proposition.DECAY_K * 7), within(1e-9))
                .isCloseTo(0.397, within(0.001));
        assertThat(decision.accessed(NOW.plus(Duration.ofDays(7))).effectiveConfidence(NOW.plus(Duration.ofDays(7))))
                .as("being read does not refresh it; only restating does")
                .isCloseTo(0.397, within(0.001));
    }

    @Test
    void aPinnedOrUndecayingPropositionDoesNotFade() {
        Proposition answer = Proposition.stated(BILLING, "qa:currency", "Q: currency? A: EUR", KnowledgeType.PROCEDURAL,
                1.0, 0.8, 0.5, true, new SourceRef(new WorkId("w1"), 3), "human:human", NOW);

        assertThat(answer.effectiveConfidence(NOW.plus(Duration.ofDays(365)))).isEqualTo(1.0);
        assertThat(decision(0.7, 0).effectiveConfidence(NOW.plus(Duration.ofDays(365)))).isEqualTo(0.7);
    }

    @Test
    void absorbingTheSameStatementCombinesConfidenceJoinsSourcesAndRestartsFading() {
        java.util.UUID id = java.util.UUID.fromString("00000000-0000-0000-0000-000000000004");
        Proposition first = decision(0.6, 0.05).withId(id);
        Proposition again = Proposition.stated(BILLING, "readiness:w1", "  requirements w1 were judged   READY. ",
                KnowledgeType.EPISODIC, 0.5, 0.9, 0.05, false, new SourceRef(new WorkId("w2"), 7), "agent:readiness",
                NOW.plus(Duration.ofDays(3)));
        Instant later = NOW.plus(Duration.ofDays(3));

        assertThat(first.sameStatementAs(again)).as("case and spacing are ignored").isTrue();
        Proposition reinforced = first.withStatus(PropositionStatus.STALE).absorbEvidence(again, later);

        assertThat(reinforced.id()).isEqualTo(id);
        assertThat(reinforced.confidence()).isCloseTo(0.8, within(1e-9));
        assertThat(reinforced.importance()).isEqualTo(0.9);
        assertThat(reinforced.reinforceCount()).isEqualTo(1);
        assertThat(reinforced.status()).isEqualTo(PropositionStatus.ACTIVE);
        assertThat(reinforced.sources()).containsExactly(new SourceRef(new WorkId("w1"), 2),
                new SourceRef(new WorkId("w2"), 7));
        assertThat(reinforced.revised()).isEqualTo(later);
        assertThat(reinforced.effectiveConfidence(later)).isCloseTo(0.8, within(1e-9));
        assertThat(reinforced.absorbEvidence(again, later).sources()).as("a source is listed once").hasSize(2);
    }

    @Test
    void itsTextIsLeftOutOfToStringAndItsFieldsAreChecked() {
        assertThat(decision(0.8, 0.05).toString()).doesNotContain("judged").contains("EPISODIC");
        assertThatIllegalArgumentException().isThrownBy(() -> decision(1.2, 0.05));
        assertThatIllegalArgumentException().isThrownBy(() -> decision(-0.1, 0.05))
                .withMessage("A proposition's confidence lies in [0, 1], not -0.1");
        assertThatIllegalArgumentException().isThrownBy(() -> decision(0.8, -1));
        assertThatIllegalArgumentException().isThrownBy(() -> Proposition.stated(BILLING, "s", " ",
                KnowledgeType.SEMANTIC, 0.5, 0.5, 0, false, null, "agent:readiness", NOW));
        assertThatIllegalArgumentException().isThrownBy(() -> Proposition.stated(BILLING, null, "text",
                KnowledgeType.SEMANTIC, 0.5, 0.5, 0, false, null, "agent:readiness", NOW))
                .withMessage("A proposition needs a subject");
        assertThatIllegalArgumentException().isThrownBy(() -> new SourceRef(new WorkId("w1"), 0));
    }

    @Test
    void aSavedPropositionNamesItsIdInToString() {
        java.util.UUID id = java.util.UUID.fromString("00000000-0000-0000-0000-000000000009");

        assertThat(decision(0.8, 0.05).withId(id).toString()).startsWith("Proposition[id=" + id + ", ");
    }

    @Test
    void aLevelOrACountOfReinforcementsBelowNothingIsRefusedAndNoSourcesAreNone() {
        assertThatIllegalArgumentException().isThrownBy(() -> stored(-1, 0, java.util.List.of()))
                .withMessage("Decay, level and reinforcements cannot be negative");
        assertThatIllegalArgumentException().isThrownBy(() -> stored(0, -1, java.util.List.of()))
                .withMessage("Decay, level and reinforcements cannot be negative");
        assertThat(stored(0, 0, null).sources()).isEmpty();
    }

    @Test
    void evidenceThatIsPinnedPinsWhatItReinforcesAndAPinnedOneStaysPinned() {
        Proposition unpinned = decision(0.6, 0.05);
        Proposition pinned = Proposition.stated(BILLING, "readiness:w1", "Requirements w1 were judged READY.",
                KnowledgeType.EPISODIC, 0.6, 0.5, 0.05, true, null, "human:human", NOW);

        assertThat(unpinned.absorbEvidence(pinned, NOW).pinned()).isTrue();
        assertThat(pinned.absorbEvidence(unpinned, NOW).pinned()).isTrue();
        assertThat(unpinned.absorbEvidence(unpinned, NOW).pinned()).isFalse();
    }

    private static Proposition stored(int level, int reinforceCount, java.util.List<SourceRef> sources) {
        return new Proposition(null, BILLING, "readiness:w1", "Requirements w1 were judged READY.",
                KnowledgeType.EPISODIC, 0.8, 0.5, 0.05, level, PropositionStatus.ACTIVE, false, reinforceCount, sources,
                "agent:readiness", NOW, NOW, null);
    }

    private static Proposition decision(double confidence, double decay) {
        return Proposition.stated(BILLING, "readiness:w1", "Requirements w1 were judged READY.", KnowledgeType.EPISODIC,
                confidence, 0.5, decay, false, new SourceRef(new WorkId("w1"), 2), "agent:readiness", NOW);
    }
}
