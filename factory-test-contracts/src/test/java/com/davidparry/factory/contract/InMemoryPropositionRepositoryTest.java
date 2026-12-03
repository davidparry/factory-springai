package com.davidparry.factory.contract;

import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.dice.proposition.PropositionRepository;
import com.embabel.dice.proposition.store.InMemoryPropositionRepository;

/** DICE's own in-memory repository, which the {@code memory} long-term backend is. */
class InMemoryPropositionRepositoryTest extends PropositionRepositoryContract {

    @Override
    protected PropositionRepository newPropositions(EmbeddingService embeddings) {
        return new InMemoryPropositionRepository(embeddings);
    }
}
