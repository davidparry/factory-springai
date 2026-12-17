package com.davidparry.factory.domain.longterm;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryContextLocks;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.Assertions.within;

class FactAdmissionPolicyTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private static final Instant LATER = NOW.plus(Duration.ofDays(2));

    private final InMemoryPropositionRepository repository = new InMemoryPropositionRepository();

    private final MemoryAdmissionService admissions = new MemoryAdmissionService(this.repository,
            new FactAdmissionPolicy(LongTermSettings.defaults()), new InMemoryContextLocks());

    @Test
    void aProposalBelowTheFloorOrAboutNoEntityIsRejected() {
        assertThat(this.admissions.admit(answer("qa:scope", "Q: scope? A: billing", 0.29, source("w1", 1)), NOW))
                .isEqualTo(Admission.REJECTED);
        assertThat(this.admissions.admit(answer(":scope", "Q: scope? A: billing", 0.9, source("w1", 1)), NOW))
                .isEqualTo(Admission.REJECTED);
        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW)).isEmpty();
    }

    @Test
    void theSameStatementCountsAsEvidenceOnlyOncePerOriginGroup() {
        assertThat(this.admissions.admit(verdict(0.6, source("w1", 1, "agent:readiness on w1")), NOW))
                .isEqualTo(Admission.ADDED);
        assertThat(this.admissions.admit(verdict(0.6, source("w1", 1, "agent:readiness on w1")), NOW))
                .isEqualTo(Admission.UNCHANGED);

        assertThat(this.admissions.admit(verdict(0.5, source("w1", 4, "agent:readiness on w1")), LATER))
                .as("the same judge on the same work again").isEqualTo(Admission.REINFORCED);
        assertThat(active("readiness:w1")).satisfies(held -> {
            assertThat(held.confidence()).isEqualTo(0.6);
            assertThat(held.reinforceCount()).isZero();
            assertThat(held.revised()).isEqualTo(NOW);
            assertThat(held.sources()).hasSize(2);
        });

        assertThat(this.admissions.admit(verdict(0.5, source("w2", 2)), LATER)).isEqualTo(Admission.REINFORCED);
        assertThat(active("readiness:w1")).satisfies(held -> {
            assertThat(held.confidence()).isCloseTo(0.8, within(1e-9));
            assertThat(held.reinforceCount()).isEqualTo(1);
            assertThat(held.revised()).isEqualTo(LATER);
        });
    }

    @Test
    void aDifferentStatementWithAsMuchAuthoritySupersedesAndTheOldOneStopsHolding() {
        this.admissions.admit(answer("qa:currency", "Q: currency? A: USD", 1.0, source("w1", 1)), NOW);

        assertThat(this.admissions.admit(answer("qa:currency", "Q: currency? A: EUR", 1.0, source("w2", 1)), LATER))
                .isEqualTo(Admission.SUPERSEDED);

        assertThat(this.repository.findBySubject(BILLING, "qa:currency")).satisfiesExactly(
                old -> {
                    assertThat(old.status()).isEqualTo(PropositionStatus.SUPERSEDED);
                    assertThat(old.validity()).isEqualTo(new Validity(NOW, LATER));
                },
                current -> {
                    assertThat(current.status()).isEqualTo(PropositionStatus.ACTIVE);
                    assertThat(current.validity().to()).isNull();
                });
    }

    /** A pinned answer used to give way to any newer statement; now only a statement with as much authority replaces it. */
    @Test
    void anAgentsStatementOverAPersonsPinnedAnswerIsContestedAndTheAnswerStays() {
        this.admissions.admit(answer("qa:scope", "Q: scope? A: billing", 1.0, source("w1", 1)), NOW);

        Proposition observation = observation("qa:scope", "Q: scope? A: refunds", source("w2", 3));
        assertThat(this.admissions.admit(observation, LATER)).isEqualTo(Admission.CONTESTED);
        assertThat(this.admissions.admit(observation, LATER)).isEqualTo(Admission.UNCHANGED);
        assertThat(this.admissions.admit(observation("qa:scope", "Q: scope? A: refunds", source("w3", 1)), LATER))
                .as("saying it again corroborates the contested statement").isEqualTo(Admission.CONTESTED);

        assertThat(active("qa:scope")).satisfies(answer -> {
            assertThat(answer.text()).isEqualTo("Q: scope? A: billing");
            assertThat(answer.pinned()).isTrue();
        });
        assertThat(this.repository.findBySubject(BILLING, "qa:scope"))
                .filteredOn(held -> held.status() == PropositionStatus.CONTESTED)
                .singleElement()
                .satisfies(contested -> {
                    assertThat(contested.text()).isEqualTo("Q: scope? A: refunds");
                    assertThat(contested.sources()).hasSize(2);
                    assertThat(contested.authority()).isEqualTo(Authority.AGENT_OBSERVATION);
                });
    }

    @Test
    void pinningGivesNoAuthority() {
        this.admissions.admit(Proposition.stated(BILLING, "qa:scope", "Q: scope? A: billing", KnowledgeType.PROCEDURAL,
                0.9, 0.5, 0, true, source("w1", 1), "source:import", NOW), NOW);

        assertThat(this.admissions.admit(observation("qa:scope", "Q: scope? A: refunds", source("w2", 1)), LATER))
                .isEqualTo(Admission.SUPERSEDED);
        assertThat(active("qa:scope").text()).isEqualTo("Q: scope? A: refunds");
    }

    @Test
    void aStatementThatBecomesActiveSettlesTheContestedOnesThatSayTheSame() {
        this.admissions.admit(answer("qa:currency", "Q: currency? A: USD", 1.0, source("w1", 1)), NOW);
        this.admissions.admit(observation("qa:currency", "Q: currency? A: EUR", source("w2", 1)), NOW);
        this.admissions.admit(observation("qa:currency", "Q: currency? A: GBP", source("w3", 1)), NOW);

        assertThat(this.admissions.admit(answer("qa:currency", "Q: currency? A: EUR", 1.0, source("w4", 1)), LATER))
                .isEqualTo(Admission.SUPERSEDED);

        assertThat(this.repository.findBySubject(BILLING, "qa:currency"))
                .extracting(Proposition::text, Proposition::status)
                .containsExactlyInAnyOrder(
                        tuple("Q: currency? A: USD", PropositionStatus.SUPERSEDED),
                        tuple("Q: currency? A: EUR", PropositionStatus.SUPERSEDED),
                        tuple("Q: currency? A: GBP", PropositionStatus.CONTESTED),
                        tuple("Q: currency? A: EUR", PropositionStatus.ACTIVE));
    }

    /** The gates took these for one question answered twice; under fact keys they are two facts. */
    @Test
    void answersAboutTwoThingsAreTwoFactsHoweverAlikeTheirQuestions() {
        assertThat(this.admissions.admit(answer("qa:retention period for records",
                "Q: retention period for records? A: 7 years", 1.0, source("w1", 1)), NOW)).isEqualTo(Admission.ADDED);
        assertThat(this.admissions.admit(answer("qa:retention period for invoices",
                "Q: retention period for invoices? A: 10 years", 1.0, source("w2", 1)), NOW)).isEqualTo(Admission.ADDED);
        assertThat(this.admissions.admit(answer("qa:billing scope", "Q: retention period for invoices? A: 10 years",
                1.0, source("w3", 1)), NOW)).as("nor does the same text under another key reinforce it")
                .isEqualTo(Admission.ADDED);

        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW)).hasSize(3);
    }

    @Test
    void aQualifiedStatementSitsBesideTheRuleAndIsStoredUnderItsCanonicalSubject() {
        this.admissions.admit(answer("retention:period", "Records are kept 7 years.", 1.0, source("w1", 1)), NOW);

        assertThat(this.admissions.admit(answer("retention:period[tier=gold;region=eu]", "EU gold records are kept 10 years.",
                1.0, source("w2", 1)), NOW)).isEqualTo(Admission.ADDED);
        assertThat(this.admissions.admit(answer("retention:period[region=eu;tier=gold]", "EU gold records are kept 12 years.",
                1.0, source("w3", 1)), LATER)).isEqualTo(Admission.SUPERSEDED);

        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), LATER))
                .extracting(Proposition::subject)
                .containsExactlyInAnyOrder("retention:period", "retention:period[region=eu;tier=gold]");
    }

    /** A person's answer settles a task's question; an approved policy outranks it, and it does not outrank the policy. */
    @Test
    void anAnswerGivesWayToAnApprovedPolicyButAPolicyDoesNotGiveWayToAnAnswer() {
        this.admissions.admit(answer("qa:currency", "Q: currency? A: USD", 1.0, source("w1", 1)), NOW);

        assertThat(this.admissions.admit(answer("qa:currency", "Q: currency? A: EUR", 1.0, source("w2", 1))
                .withAuthority(Authority.APPROVED_POLICY), NOW)).isEqualTo(Admission.SUPERSEDED);
        assertThat(this.admissions.admit(answer("qa:currency", "Q: currency? A: GBP", 1.0, source("w3", 1)), LATER))
                .isEqualTo(Admission.CONTESTED);

        assertThat(active("qa:currency")).satisfies(policy -> {
            assertThat(policy.text()).isEqualTo("Q: currency? A: EUR");
            assertThat(policy.authority()).isEqualTo(Authority.APPROVED_POLICY);
        });
    }

    @Test
    void corroborationTakesTheStrongerAuthority() {
        this.admissions.admit(observation("qa:currency", "Q: currency? A: EUR", source("w1", 1)), NOW);

        this.admissions.admit(answer("qa:currency", "Q: currency? A: EUR", 1.0, source("w2", 1)), LATER);
        this.admissions.admit(observation("qa:currency", "Q: currency? A: EUR", source("w3", 1)), LATER);

        assertThat(active("qa:currency").authority()).isEqualTo(Authority.HUMAN_ANSWER);
    }

    private Proposition active(String subject) {
        List<Proposition> active = this.repository.findBySubject(BILLING, subject).stream()
                .filter(held -> held.status() == PropositionStatus.ACTIVE)
                .toList();
        assertThat(active).hasSize(1);
        return active.getFirst();
    }

    private static Proposition answer(String subject, String text, double confidence, SourceRef source) {
        return Proposition.stated(BILLING, subject, text, KnowledgeType.PROCEDURAL, confidence, 0.8, 0, true, source,
                "human:human", NOW).withAuthority(Authority.HUMAN_ANSWER);
    }

    private static Proposition observation(String subject, String text, SourceRef source) {
        return Proposition.stated(BILLING, subject, text, KnowledgeType.PROCEDURAL, 0.7, 0.5, 0, false, source,
                "agent:clarification", NOW);
    }

    private static Proposition verdict(double confidence, SourceRef source) {
        return Proposition.stated(BILLING, "readiness:w1", "Requirements w1 were judged READY.", KnowledgeType.EPISODIC,
                confidence, 0.5, 0.05, false, source, "agent:readiness", NOW);
    }

    private static SourceRef source(String work, long sequence) {
        return new SourceRef(new WorkId(work), sequence);
    }

    private static SourceRef source(String work, long sequence, String originGroup) {
        return new SourceRef(new WorkId(work), sequence, originGroup);
    }
}
