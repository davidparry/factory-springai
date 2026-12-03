package com.davidparry.factory.adapter.jdbc;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.common.core.types.TextSimilaritySearchRequest;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionQuery;
import com.embabel.dice.proposition.PropositionRepository;
import com.embabel.dice.proposition.PropositionStatus;

import com.davidparry.factory.contract.PropositionRepositoryContract;
import com.davidparry.factory.testsupport.WordEmbeddings;

import static com.davidparry.factory.contract.ContractNames.unique;
import static org.assertj.core.api.Assertions.assertThat;

class JdbcPropositionRepositoryIT extends PropositionRepositoryContract {

    private static final Instant NOW = Instant.parse("2026-10-01T12:00:00Z");

    @Override
    protected PropositionRepository newPropositions(EmbeddingService embeddings) {
        return JdbcMemoryDatabase.propositions(embeddings);
    }

    @Test
    void anotherProcessFindsWhatOneSavedByMeaning() {
        PropositionRepository first = newPropositions(new WordEmbeddings());
        PropositionRepository second = JdbcMemoryDatabase.anotherPropositions(new WordEmbeddings());
        String context = unique("product");
        Proposition saved = first.save(Proposition.create(UUID.randomUUID().toString(), context,
                "A refund reverses the invoice.", List.of(), 0.9, 0.0, 0.5, "it", List.of(), NOW, NOW, NOW,
                PropositionStatus.ACTIVE, 0, List.of(), 0, Map.of(), null, null, List.of(), NOW, NOW, false));

        assertThat(second.findById(saved.getId())).isEqualTo(saved);
        assertThat(second.findSimilarWithScores(TextSimilaritySearchRequest.create("refund the invoice", 0.5, 5),
                PropositionQuery.againstContext(context))).singleElement()
                .satisfies(result -> assertThat(result.getMatch()).isEqualTo(saved));
    }
}
