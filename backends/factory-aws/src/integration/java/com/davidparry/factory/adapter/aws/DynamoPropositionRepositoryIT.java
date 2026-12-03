package com.davidparry.factory.adapter.aws;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionRepository;
import com.embabel.dice.proposition.PropositionStatus;

import com.davidparry.factory.contract.PropositionRepositoryContract;
import com.davidparry.factory.testsupport.WordEmbeddings;

import static com.davidparry.factory.contract.ContractNames.unique;
import static org.assertj.core.api.Assertions.assertThat;

class DynamoPropositionRepositoryIT extends PropositionRepositoryContract {

    private static final Instant NOW = Instant.parse("2026-10-01T12:00:00Z");

    private final FlociAws.Opened opened = new FlociAws.Opened();

    @Override
    protected PropositionRepository newPropositions(EmbeddingService embeddings) {
        return new DynamoPropositions(this.opened.add(FlociAws.freshTables()), embeddings);
    }

    @AfterEach
    void close() throws Exception {
        this.opened.closeAll();
    }

    @Test
    void aPropositionMovedToAnotherContextLeavesTheFirst() {
        PropositionRepository propositions = newPropositions(new WordEmbeddings());
        String billing = unique("billing");
        String shipping = unique("shipping");
        Proposition filed = propositions.save(proposition(UUID.randomUUID().toString(), billing));

        Proposition moved = propositions.save(proposition(filed.getId(), shipping));

        assertThat(propositions.findByContextIdValue(billing)).isEmpty();
        assertThat(propositions.findByContextIdValue(shipping)).containsExactly(moved);
        assertThat(propositions.findById(filed.getId())).isEqualTo(moved);
        assertThat(propositions.count()).isEqualTo(1);
    }

    private static Proposition proposition(String id, String context) {
        return Proposition.create(id, context, "A refund reverses the invoice.", List.of(), 0.9, 0.0, 0.5, "it",
                List.of(), NOW, NOW, NOW, PropositionStatus.ACTIVE, 0, List.of(), 0, Map.of(), null, null, List.of(),
                NOW, NOW, false);
    }
}
