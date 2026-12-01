package com.davidparry.factory.adapter.obsidian;

import java.nio.file.Path;

import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.contract.PropositionRepositoryContract;
import com.davidparry.factory.domain.longterm.PropositionRepository;

/** The port's contract on a fresh vault folder per test. */
class ObsidianPropositionRepositoryIT extends PropositionRepositoryContract {

    @TempDir
    Path vault;

    @Override
    protected PropositionRepository newRepository() {
        return new ObsidianPropositionRepository(this.vault.resolve("factory"));
    }
}
