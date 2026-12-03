package com.davidparry.factory.adapter.mongodb;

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

class MongoPropositionRepositoryIT extends PropositionRepositoryContract {

    private static final Instant NOW = Instant.parse("2026-10-01T12:00:00Z");

    @Override
    protected PropositionRepository newPropositions(EmbeddingService embeddings) {
        MongoServer.clear();
        return new MongoPropositions(MongoServer.collections(), embeddings);
    }

    @Test
    void anotherProcessReadsWhatOneSaved() {
        Proposition saved = newPropositions(new WordEmbeddings()).save(Proposition.create(UUID.randomUUID().toString(),
                unique("product"), "A refund reverses the invoice.", List.of(), 0.9, 0.0, 0.5, "it", List.of(), NOW,
                NOW, NOW, PropositionStatus.ACTIVE, 0, List.of(), 0, Map.of(), null, null, List.of(), NOW, NOW, false));

        PropositionRepository another = new MongoPropositions(MongoServer.collections(), new WordEmbeddings());

        assertThat(another.findById(saved.getId())).isEqualTo(saved);
        assertThat(another.count()).isEqualTo(1);
    }
}
