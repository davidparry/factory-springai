package com.davidparry.factory.adapter.redis;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionRepository;
import com.embabel.dice.proposition.PropositionStatus;

import com.davidparry.factory.contract.PropositionRepositoryContract;
import com.davidparry.factory.testsupport.WordEmbeddings;

import static com.davidparry.factory.contract.ContractNames.unique;
import static org.assertj.core.api.Assertions.assertThat;

class RedisPropositionRepositoryIT extends PropositionRepositoryContract {

    private static final Instant NOW = Instant.parse("2026-10-01T12:00:00Z");

    @Override
    protected PropositionRepository newPropositions(EmbeddingService embeddings) {
        RedisServer.flush();
        return new RedisPropositions(RedisServer.template(), "factory", embeddings);
    }

    @Test
    void aPropositionMovedToAnotherContextLeavesTheFirst() {
        PropositionRepository propositions = newPropositions(new WordEmbeddings());
        String billing = unique("billing");
        String shipping = unique("shipping");
        Proposition filed = propositions.save(proposition(billing));

        Proposition moved = propositions.save(Proposition.create(filed.getId(), shipping, filed.getText(), List.of(),
                0.9, 0.0, 0.5, "it", List.of(), NOW, NOW, NOW, PropositionStatus.ACTIVE, 0, List.of(), 0, Map.of(), null,
                null, List.of(), NOW, NOW, false));

        assertThat(propositions.findByContextIdValue(billing)).isEmpty();
        assertThat(propositions.findByContextIdValue(shipping)).containsExactly(moved);
        assertThat(RedisServer.template().opsForHash().size("factory:propositions:{" + shipping + "}:propositions"))
                .isEqualTo(1);
        assertThat(propositions.count()).isEqualTo(1);
    }

    @Test
    void anotherProcessReadsWhatOneSaved() {
        Proposition saved = newPropositions(new WordEmbeddings()).save(proposition(unique("product")));

        PropositionRepository another = new RedisPropositions(RedisServer.template(), "factory", new WordEmbeddings());

        assertThat(another.findById(saved.getId())).isEqualTo(saved);
    }

    private static Proposition proposition(String context) {
        return Proposition.create(UUID.randomUUID().toString(), context, "A refund reverses the invoice.", List.of(),
                0.9, 0.0, 0.5, "it", List.of(), NOW, NOW, NOW, PropositionStatus.ACTIVE, 0, List.of(), 0, Map.of(), null,
                null, List.of(), NOW, NOW, false);
    }
}
