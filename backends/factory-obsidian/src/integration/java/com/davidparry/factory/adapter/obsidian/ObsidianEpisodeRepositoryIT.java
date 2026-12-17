package com.davidparry.factory.adapter.obsidian;

import java.nio.file.Path;

import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.contract.EpisodeRepositoryContract;
import com.davidparry.factory.domain.episodic.EpisodeRepository;

/** The port's contract on a fresh vault folder per test. */
class ObsidianEpisodeRepositoryIT extends EpisodeRepositoryContract {

    @TempDir
    Path vault;

    @Override
    protected EpisodeRepository newRepository() {
        return new ObsidianEpisodeRepository(this.vault.resolve("factory"));
    }
}
