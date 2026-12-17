package com.davidparry.factory.domain.longterm;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class MemoryAdmissionServiceTest {

    private static final ContextId BILLING = new ContextId("product:billing");

    private static final ContextId SEARCH = new ContextId("product:search");

    private static final Instant NOW = Instant.parse("2026-10-01T00:00:00Z");

    private final InMemoryPropositionRepository repository = new InMemoryPropositionRepository();

    private final List<String> locks = new ArrayList<>();

    private final ContextLocks recording = (context, work) -> {
        this.locks.add("lock " + context.value());
        work.run();
        this.locks.add("unlock " + context.value());
    };

    private final MemoryAdmissionService admissions = new MemoryAdmissionService(this.repository,
            new GateAdmissionPolicy(LongTermSettings.defaults()), this.recording);

    @Test
    void eachAdmissionDecidesAndWritesWhileItsContextIsLocked() {
        assertThat(this.admissions.admit(answer(BILLING, "Q: currency? A: EUR", 1), NOW)).isEqualTo(Admission.ADDED);
        assertThat(this.admissions.admit(answer(SEARCH, "Q: currency? A: USD", 1), NOW)).isEqualTo(Admission.ADDED);

        assertThat(this.locks).containsExactly("lock product:billing", "unlock product:billing", "lock product:search",
                "unlock product:search");
    }

    @Test
    void holdingAContextAdmitsManyProposalsUnderOneLockAndRefusesAnotherContextsProposal() {
        List<Admission> admitted = new ArrayList<>();

        this.admissions.holding(BILLING, admitter -> {
            admitted.add(admitter.admit(answer(BILLING, "Q: currency? A: EUR", 1), NOW));
            admitted.add(admitter.admit(answer(BILLING, "Q: currency? A: EUR", 1), NOW));
            assertThatIllegalArgumentException().isThrownBy(() -> admitter.admit(answer(SEARCH, "Q: scope? A: all", 2), NOW))
                    .withMessage("A proposal for context 'product:search' cannot be admitted while 'product:billing' is held");
        });

        assertThat(admitted).containsExactly(Admission.ADDED, Admission.UNCHANGED);
        assertThat(this.locks).containsExactly("lock product:billing", "unlock product:billing");
        assertThat(this.repository.query(PropositionQuery.forContext(SEARCH), NOW)).isEmpty();
    }

    @Test
    void aPolicyReadsEachSubjectAndTypeOnceAndItsWritesAreSavedInOrder() {
        List<Proposition> held = new ArrayList<>();
        AdmissionPolicy policy = (proposal, holdings, now) -> {
            assertThat(holdings.onSubject("qa:currency")).isSameAs(holdings.onSubject("qa:currency"));
            assertThat(holdings.active(KnowledgeType.PROCEDURAL)).isSameAs(holdings.active(KnowledgeType.PROCEDURAL));
            held.addAll(holdings.onSubject("qa:currency"));
            return held.isEmpty() ? new AdmissionPolicy.Decision(Admission.ADDED, List.of(proposal))
                    : new AdmissionPolicy.Decision(Admission.SUPERSEDED,
                            List.of(held.getFirst().withStatus(PropositionStatus.SUPERSEDED), proposal));
        };
        MemoryAdmissionService admissions = new MemoryAdmissionService(this.repository, policy, this.recording);

        admissions.admit(answer(BILLING, "Q: currency? A: USD", 1), NOW);
        assertThat(admissions.admit(answer(BILLING, "Q: currency? A: EUR", 2), NOW)).isEqualTo(Admission.SUPERSEDED);

        assertThat(this.repository.findBySubject(BILLING, "qa:currency")).extracting(Proposition::status)
                .containsExactly(PropositionStatus.SUPERSEDED, PropositionStatus.ACTIVE);
    }

    @Test
    void revokingWithdrawsAPropositionUnderItsContextsLock() {
        this.admissions.admit(answer(BILLING, "Q: currency? A: EUR", 1), NOW);
        UUID id = this.repository.findBySubject(BILLING, "qa:currency").getFirst().id();
        this.locks.clear();
        Instant later = NOW.plus(Duration.ofHours(3));

        assertThat(this.admissions.revoke(id, later)).hasValueSatisfying(revoked -> {
            assertThat(revoked.status()).isEqualTo(PropositionStatus.REVOKED);
            assertThat(revoked.validity()).isEqualTo(new Validity(NOW, later));
        });

        assertThat(this.repository.findById(id)).hasValueSatisfying(
                stored -> assertThat(stored.status()).isEqualTo(PropositionStatus.REVOKED));
        assertThat(this.locks).containsExactly("lock product:billing", "unlock product:billing");
        assertThat(this.admissions.revoke(UUID.randomUUID(), later)).isEmpty();
    }

    private static Proposition answer(ContextId context, String text, long sequence) {
        return Proposition.stated(context, "qa:" + text.substring(3, text.indexOf('?')), text, KnowledgeType.PROCEDURAL,
                1.0, 0.8, 0, true, new SourceRef(new WorkId("w1"), sequence), "human:human", NOW);
    }
}
