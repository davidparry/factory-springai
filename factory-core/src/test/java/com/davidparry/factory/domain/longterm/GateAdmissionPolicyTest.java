package com.davidparry.factory.domain.longterm;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryContextLocks;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class GateAdmissionPolicyTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private final InMemoryPropositionRepository repository = new InMemoryPropositionRepository();

    private final MemoryAdmissionService admissions = admissions(LongTermSettings.defaults());

    @Test
    void aProposalBelowTheFloorIsRejected() {
        assertThat(this.admissions.admit(proposal("Q: scope? A: billing", 0.29, "w1", 1), NOW))
                .isEqualTo(Admission.REJECTED);
        assertThat(this.repository.findBySubject(BILLING, "qa:scope")).isEmpty();
    }

    @Test
    void theSameStatementIsReinforcedOncePerSourceAndADifferentOneSupersedes() {
        assertThat(this.admissions.admit(proposal("Q: scope? A: billing", 0.6, "w1", 1), NOW)).isEqualTo(Admission.ADDED);
        assertThat(this.admissions.admit(proposal("Q: scope? A: billing", 0.6, "w1", 1), NOW))
                .isEqualTo(Admission.UNCHANGED);
        assertThat(this.admissions.admit(proposal("q: scope?  a: BILLING", 0.5, "w2", 4), NOW))
                .isEqualTo(Admission.REINFORCED);
        assertThat(this.repository.findBySubject(BILLING, "qa:scope")).singleElement().satisfies(stored -> {
            assertThat(stored.confidence()).isCloseTo(0.8, within(1e-9));
            assertThat(stored.reinforceCount()).isEqualTo(1);
        });

        assertThat(this.admissions.admit(proposal("Q: scope? A: billing and refunds", 0.9, "w3", 2), NOW))
                .isEqualTo(Admission.SUPERSEDED);
        assertThat(this.repository.findBySubject(BILLING, "qa:scope"))
                .extracting(Proposition::status)
                .containsExactlyInAnyOrder(PropositionStatus.SUPERSEDED, PropositionStatus.ACTIVE);

        assertThat(this.admissions.admit(proposal("Q: scope? A: billing only", 0.9, "w4", 2), NOW))
                .as("only the active statement is superseded again").isEqualTo(Admission.SUPERSEDED);
        assertThat(this.repository.findBySubject(BILLING, "qa:scope"))
                .extracting(Proposition::status)
                .containsExactlyInAnyOrder(PropositionStatus.SUPERSEDED, PropositionStatus.SUPERSEDED,
                        PropositionStatus.ACTIVE);
    }

    @Test
    void theSameStatementOnAnotherSubjectIsReinforcedNotDuplicated() {
        assertThat(this.admissions.admit(proposal("qa:scope", "Q: scope? A: billing only", 0.6, "w1", 1), NOW))
                .isEqualTo(Admission.ADDED);
        assertThat(this.admissions.admit(proposal("qa:billing scope", "Q: scope? A: billing only", 0.7, "w2", 3), NOW))
                .isEqualTo(Admission.REINFORCED);

        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW)).singleElement().satisfies(stored -> {
            assertThat(stored.subject()).isEqualTo("qa:scope");
            assertThat(stored.reinforceCount()).isEqualTo(1);
        });
    }

    @Test
    void aDifferentAnswerToASimilarQuestionContradictsTheOlderOne() {
        assertThat(this.admissions.admit(proposal("qa:the retention period",
                "Q: the retention period? A: 30 days", 0.9, "w1", 1), NOW)).isEqualTo(Admission.ADDED);
        assertThat(this.admissions.admit(proposal("qa:retention period",
                "Q: retention period? A: 90 days", 0.9, "w2", 1), NOW)).isEqualTo(Admission.CONTRADICTED);

        assertThat(this.repository.findBySubject(BILLING, "qa:the retention period"))
                .extracting(Proposition::status)
                .containsExactly(PropositionStatus.CONTRADICTED);
        assertThat(this.repository.findBySubject(BILLING, "qa:retention period"))
                .extracting(Proposition::status)
                .containsExactly(PropositionStatus.ACTIVE);
    }

    /** What {@link FactAdmissionPolicy} keeps as two facts, the gates take for one question answered twice. */
    @Test
    void answersAboutTwoThingsWhoseQuestionsShareWordsContradictEachOther() {
        assertThat(this.admissions.admit(proposal("qa:retention period for records",
                "Q: retention period for records? A: 7 years", 0.9, "w1", 1), NOW)).isEqualTo(Admission.ADDED);
        assertThat(this.admissions.admit(proposal("qa:retention period for invoices",
                "Q: retention period for invoices? A: 10 years", 0.9, "w2", 1), NOW)).isEqualTo(Admission.CONTRADICTED);

        assertThat(this.repository.findBySubject(BILLING, "qa:retention period for records"))
                .extracting(Proposition::status)
                .containsExactly(PropositionStatus.CONTRADICTED);
    }

    @Test
    void anAnswerToAnUnrelatedQuestionIsAddedAlongside() {
        assertThat(this.admissions.admit(proposal("qa:the retention period",
                "Q: the retention period? A: 30 days", 0.9, "w1", 1), NOW)).isEqualTo(Admission.ADDED);
        assertThat(this.admissions.admit(proposal("qa:invoice currency", "Q: invoice currency? A: EUR", 0.9, "w2", 1),
                NOW)).isEqualTo(Admission.ADDED);

        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW)).hasSize(2);
    }

    @Test
    void similarQuestionAtZeroDoesNotContradict() {
        MemoryAdmissionService admissions = admissions(new LongTermSettings(0.3, 0.2, 0.05, 0.8, 0.5, 5, 0, 3));
        assertThat(admissions.admit(proposal("qa:the retention period", "Q: the retention period? A: 30 days", 0.9, "w1",
                1), NOW)).isEqualTo(Admission.ADDED);
        assertThat(admissions.admit(proposal("qa:retention period", "Q: retention period? A: 90 days", 0.9, "w2", 1),
                NOW)).isEqualTo(Admission.ADDED);
        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW)).hasSize(2);
    }

    /** The gates take no account of authority: a pinned answer gives way to any newer statement on its subject. */
    @Test
    void aNewerStatementSupersedesAPinnedAnswerWhoeverMadeIt() {
        this.admissions.admit(Proposition.stated(BILLING, "qa:scope", "Q: scope? A: billing", KnowledgeType.PROCEDURAL,
                1.0, 0.8, 0, true, new SourceRef(new WorkId("w1"), 1), "human:human", NOW), NOW);

        assertThat(this.admissions.admit(Proposition.stated(BILLING, "qa:scope", "Q: scope? A: refunds",
                KnowledgeType.PROCEDURAL, 0.6, 0.5, 0, false, new SourceRef(new WorkId("w2"), 1), "agent:clarification",
                NOW), NOW)).isEqualTo(Admission.SUPERSEDED);
        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW)).singleElement()
                .extracting(Proposition::text).isEqualTo("Q: scope? A: refunds");
    }

    private MemoryAdmissionService admissions(LongTermSettings settings) {
        return new MemoryAdmissionService(this.repository, new GateAdmissionPolicy(settings), new InMemoryContextLocks());
    }

    private static Proposition proposal(String text, double confidence, String work, long sequence) {
        return proposal("qa:scope", text, confidence, work, sequence);
    }

    private static Proposition proposal(String subject, String text, double confidence, String work, long sequence) {
        return Proposition.stated(BILLING, subject, text, KnowledgeType.PROCEDURAL, confidence, 0.8, 0, false,
                new SourceRef(new WorkId(work), sequence), "human:human", NOW);
    }
}
