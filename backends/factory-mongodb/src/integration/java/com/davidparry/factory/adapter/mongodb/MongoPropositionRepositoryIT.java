package com.davidparry.factory.adapter.mongodb;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.PropositionRepositoryContract;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class MongoPropositionRepositoryIT extends PropositionRepositoryContract {

    @Override
    protected PropositionRepository newRepository() {
        MongoServer.clear();
        return new MongoPropositionRepository(MongoServer.collections());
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
    void noIdFindsNothing() {
        assertThat(newRepository().findById(null)).isEmpty();
    }

    private static Proposition stated(String subject, String text) {
        return Proposition.stated(BILLING, subject, text, KnowledgeType.SEMANTIC, 0.9, 0.5, 0, false, null,
                "human:human", NOW);
    }
}
