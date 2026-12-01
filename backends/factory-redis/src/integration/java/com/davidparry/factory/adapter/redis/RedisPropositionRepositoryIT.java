package com.davidparry.factory.adapter.redis;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.PropositionRepositoryContract;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class RedisPropositionRepositoryIT extends PropositionRepositoryContract {

    @Override
    protected PropositionRepository newRepository() {
        RedisServer.flush();
        return new RedisPropositionRepository(RedisServer.template(), "factory");
    }

    @Test
    void aPropositionStaysInTheContextItWasSavedIn() {
        PropositionRepository repository = newRepository();
        Proposition saved = repository.save(Proposition.stated(BILLING, "qa:currency", "Q: currency? A: EUR",
                KnowledgeType.SEMANTIC, 0.9, 0.5, 0, false, null, "human:human", NOW));
        Proposition moved = new Proposition(saved.id(), SEARCH, saved.subject(), saved.text(), saved.type(),
                saved.confidence(), saved.importance(), saved.decay(), saved.level(), saved.status(), saved.pinned(),
                saved.reinforceCount(), saved.sources(), saved.producer(), saved.created(), saved.revised(),
                saved.lastAccessed());

        assertThatIllegalStateException().isThrownBy(() -> repository.save(moved));
        assertThat(repository.findById(saved.id())).hasValueSatisfying(
                stored -> assertThat(stored.context()).isEqualTo(BILLING));
    }
}
