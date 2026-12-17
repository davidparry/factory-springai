package com.davidparry.factory.adapter.jdbc;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.PropositionRepositoryContract;
import com.davidparry.factory.domain.longterm.Authority;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.longterm.Validity;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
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

    @Test
    void aRowWrittenBeforeProvenanceTakesItsProducersAuthorityAndHoldsSinceItWasCreated() {
        PropositionRepository repository = newRepository();
        Instant created = Instant.parse("2026-10-01T00:00:00Z");
        Proposition saved = repository.save(Proposition.stated(BILLING, "qa:currency", "Q: currency? A: EUR",
                KnowledgeType.SEMANTIC, 0.9, 0.5, 0, false, null, "human:human", created));
        JdbcMemoryDatabase.jdbc().sql("""
                UPDATE proposition SET authority = NULL, valid_from = NULL, valid_to = NULL,
                sources = '[["REQ-1", 4]]' WHERE id = :id
                """)
                .param("id", saved.id())
                .update();

        assertThat(repository.findById(saved.id())).get().satisfies(read -> {
            assertThat(read.authority()).isEqualTo(Authority.HUMAN_ANSWER);
            assertThat(read.validity()).isEqualTo(Validity.since(created));
            assertThat(read.sources()).containsExactly(new SourceRef(new WorkId("REQ-1"), 4));
        });
    }
}
