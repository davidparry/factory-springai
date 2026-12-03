package com.davidparry.factory.adapter.obsidian;

import java.nio.file.Path;
import java.time.Clock;

import org.junit.jupiter.api.io.TempDir;

import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.contract.PropositionRepositoryContract;

/** DICE's proposition contract on a fresh vault folder per test. */
class ObsidianPropositionRepositoryIT extends PropositionRepositoryContract {

    @TempDir
    Path vault;

    @Override
    protected PropositionRepository newPropositions(EmbeddingService embeddings) {
        return new ObsidianPropositions(this.vault.resolve("factory"), embeddings, Clock.systemUTC());
    }
}
