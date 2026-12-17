package com.davidparry.factory.adapter.redis;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.PropositionRepositoryContract;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class RedisPropositionRepositoryIT extends PropositionRepositoryContract {

    private static final RedisKeys KEYS = new RedisKeys("factory");

    @Override
    protected PropositionRepository newRepository() {
        RedisServer.flush();
        return new RedisPropositionRepository(RedisServer.template(), "factory");
    }

    @Test
    void aPropositionStaysInTheContextItWasSavedIn() {
        PropositionRepository repository = newRepository();
        Proposition saved = repository.save(stated());
        Proposition moved = new Proposition(saved.id(), SEARCH, saved.subject(), saved.text(), saved.type(),
                saved.confidence(), saved.importance(), saved.decay(), saved.level(), saved.status(), saved.pinned(),
                saved.reinforceCount(), saved.sources(), saved.producer(), saved.created(), saved.revised(),
                saved.lastAccessed(), saved.authority(), saved.validity());

        assertThatIllegalStateException().isThrownBy(() -> repository.save(moved));
        assertThat(repository.findById(saved.id())).hasValueSatisfying(
                stored -> assertThat(stored.context()).isEqualTo(BILLING));
    }

    @Test
    void noIdFindsNothing() {
        assertThat(newRepository().findById(null)).isEmpty();
    }

    @Test
    void anIdIndexedByASaveThatDiedBeforeWritingIsNeitherFoundNorUpdated() {
        PropositionRepository repository = newRepository();
        UUID id = UUID.randomUUID();
        RedisServer.template().opsForHash().put(KEYS.shared("propositions", "contexts"), id.toString(), BILLING.value());

        assertThat(repository.findById(id)).isEmpty();
        assertThatIllegalStateException().isThrownBy(() -> repository.save(stated().withId(id)))
                .withStackTraceContaining("Proposition " + id + " is not stored");
    }

    @Test
    void aPropositionWhoseAccessTimesWereEvictedReadsAsLastAccessedWhenSaved() {
        PropositionRepository repository = newRepository();
        Proposition saved = repository.save(stated());
        repository.touchAccessed(List.of(saved.id()), NOW.plusSeconds(3600));
        RedisServer.template().delete(KEYS.tagged("propositions", BILLING.value(), "accessed"));

        assertThat(repository.findById(saved.id())).contains(saved);
        assertThat(repository.query(PropositionQuery.forContext(BILLING), NOW)).containsExactly(saved);
    }

    private static Proposition stated() {
        return Proposition.stated(BILLING, "qa:currency", "Q: currency? A: EUR", KnowledgeType.SEMANTIC, 0.9, 0.5, 0,
                false, null, "human:human", NOW);
    }
}
