package com.davidparry.factory.adapter.jdbc;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.PropositionRepositoryContract;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionRepository;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class JdbcPropositionRepositoryIT extends PropositionRepositoryContract {

    @Override
    protected PropositionRepository newRepository() {
        return JdbcMemoryDatabase.propositionRepository();
    }

    @Test
    void aRowWhoseSourcesAreNotTheJsonThisAdapterWritesFailsToRead() {
        PropositionRepository repository = newRepository();
        Proposition saved = repository.save(Proposition.stated(BILLING, "qa:currency", "Q: currency? A: EUR",
                KnowledgeType.SEMANTIC, 0.9, 0.5, 0, false, null, "human:human", Instant.parse("2026-10-01T00:00:00Z")));
        JdbcMemoryDatabase.jdbc().sql("UPDATE proposition SET sources = '[{}]' WHERE id = :id")
                .param("id", saved.id())
                .update();

        assertThatIllegalStateException().isThrownBy(() -> repository.findById(saved.id()))
                .withMessage("Proposition sources could not be read");
    }
}
