package com.davidparry.factory.adapter.azure;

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
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class CosmosPropositionRepositoryIT extends PropositionRepositoryContract {

    private static final Instant NOW = Instant.parse("2026-10-01T12:00:00Z");

    @Override
    protected PropositionRepository newPropositions(EmbeddingService embeddings) {
        return new CosmosPropositions(FlociAzure.freshContainers(), embeddings);
    }

    @Test
    void aPropositionCosmosCannotHoldIsRefusedWithoutItsText() {
        PropositionRepository propositions = newPropositions(null);
        Proposition large = proposition(unique("product"), "SECRET_PAYLOAD" + "x".repeat(2 * 1024 * 1024));

        assertThatIllegalArgumentException().isThrownBy(() -> propositions.save(large))
                .withMessageStartingWith("Proposition " + large.getId() + " holds a document of")
                .withMessageNotContaining("SECRET_PAYLOAD");
        assertThat(propositions.findById(large.getId())).isNull();
    }

    @Test
    void anotherProcessReadsWhatOneSaved() {
        CosmosMemoryContainers containers = FlociAzure.freshContainers();
        Proposition saved = new CosmosPropositions(containers, new WordEmbeddings())
                .save(proposition(unique("product"), "A refund reverses the invoice."));

        PropositionRepository another = new CosmosPropositions(containers, new WordEmbeddings());

        assertThat(another.findById(saved.getId())).isEqualTo(saved);
        assertThat(another.count()).isEqualTo(1);
    }

    private static Proposition proposition(String context, String text) {
        return Proposition.create(UUID.randomUUID().toString(), context, text, List.of(), 0.9, 0.0, 0.5, "it",
                List.of(), NOW, NOW, NOW, PropositionStatus.ACTIVE, 0, List.of(), 0, Map.of(), null, null, List.of(),
                NOW, NOW, false);
    }
}
