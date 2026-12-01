package com.davidparry.factory.adapter.azure;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.PropositionRepositoryContract;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.PropositionStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class CosmosPropositionRepositoryIT extends PropositionRepositoryContract {

    @Override
    protected PropositionRepository newRepository() {
        return new CosmosPropositionRepository(FlociAzure.freshContainers());
    }

    @Test
    void aRefusedSecondActivePropositionKeepsItsSubjectOutOfTheError() {
        PropositionRepository repository = newRepository();
        repository.save(stated("Q: which currency do invoices use?", "Q: currency? A: EUR"));

        assertThatIllegalStateException()
                .isThrownBy(() -> repository.save(stated("Q: which currency do invoices use?", "Q: currency? A: USD")))
                .withMessageContaining(BILLING.value())
                .withMessageNotContaining("which currency")
                .withNoCause();
    }

    @Test
    void aSubjectLongerThanAnIdStillHoldsOneActiveProposition() {
        PropositionRepository repository = newRepository();
        String subject = "Q: why/how? #" + "why ".repeat(600);
        Proposition first = repository.save(stated(subject, "Q: why? A: because"));

        assertThatIllegalStateException().isThrownBy(() -> repository.save(stated(subject, "Q: why? A: no reason")));
        repository.save(first.withStatus(PropositionStatus.SUPERSEDED));
        repository.save(stated(subject, "Q: why? A: no reason"));

        assertThat(repository.findBySubject(BILLING, subject)).hasSize(2);
    }

    @Test
    void aPropositionOverADocumentsSizeIsRefusedWithoutItsText() {
        PropositionRepository repository = newRepository();
        String text = "SECRET_TEXT" + "x".repeat(CosmosMemoryContainers.MAX_DOCUMENT_BYTES);

        assertThatIllegalArgumentException().isThrownBy(() -> repository.save(stated("qa:big", text)))
                .withMessageContaining(BILLING.value())
                .withMessageContaining("at most 2 MB")
                .withMessageNotContaining("SECRET_TEXT");
        assertThat(repository.query(PropositionQuery.forContext(BILLING), NOW)).isEmpty();
    }

    @Test
    void aPropositionKeepsEveryNumberAndItsSources() {
        PropositionRepository repository = newRepository();
        Proposition saved = repository.save(Proposition.stated(BILLING, "qa:retention", "Q: retention? A: 90 days",
                KnowledgeType.PROCEDURAL, 0.1 + 0.2, 1e-7, 0.0125, true, null, "agent:readiness", NOW));

        assertThat(repository.findById(saved.id())).hasValue(saved);
    }

    @Test
    void aTouchOnAnIdNothingHoldsIsIgnored() {
        PropositionRepository repository = newRepository();

        java.util.UUID missing = java.util.UUID.randomUUID();
        repository.touchAccessed(java.util.Arrays.asList(null, missing), Instant.parse("2026-10-02T00:00:00Z"));

        assertThat(repository.findById(null)).isEmpty();
        assertThat(repository.findById(missing)).isEmpty();
    }

    @Test
    void propositionsWhoseDatabaseIsGoneFailNamingTheContextAndNotTheText() {
        PropositionRepository repository = new CosmosPropositionRepository(FlociAzure.missingContainers());

        assertThatIllegalStateException().isThrownBy(() -> repository.save(stated("qa:secret", "SECRET_TEXT")))
                .withMessageContaining(BILLING.value())
                .withMessageNotContaining("SECRET_TEXT");
        java.util.UUID id = java.util.UUID.fromString("00000000-0000-0000-0000-000000000001");
        assertThatIllegalStateException().isThrownBy(() -> repository.findById(id)).withMessageContaining(id.toString());
        assertThatIllegalStateException()
                .isThrownBy(() -> repository.query(PropositionQuery.forContext(BILLING), NOW))
                .withMessageContaining(BILLING.value());
        assertThatIllegalStateException().isThrownBy(() -> repository.touchAccessed(List.of(id), NOW))
                .withMessageContaining("access times");
    }

    private static Proposition stated(String subject, String text) {
        return Proposition.stated(BILLING, subject, text, KnowledgeType.SEMANTIC, 0.9, 0.5, 0, false, null,
                "human:human", NOW);
    }
}
