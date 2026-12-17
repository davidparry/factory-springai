package com.davidparry.factory.adapter.obsidian;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.contract.UnreachableBackendContract;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryStore;

/** A vault whose path runs through a regular file, so no folder can ever be made there. */
class ObsidianUnreachableIT extends UnreachableBackendContract {

    @TempDir
    static Path root;

    @Override
    protected MemoryStore unreachableMemoryStore() {
        return null;
    }

    @Override
    protected ContextRepository unreachableContexts() {
        return null;
    }

    @Override
    protected PropositionRepository unreachablePropositions() {
        return new ObsidianPropositionRepository(unreachableFolder());
    }

    @Override
    protected EpisodeRepository unreachableEpisodes() {
        return new ObsidianEpisodeRepository(unreachableFolder());
    }

    private static Path unreachableFolder() {
        try {
            Path file = Files.writeString(root.resolve("not-a-folder"), "a file where the vault should be");
            return file.resolve("vault").resolve("factory");
        }
        catch (IOException ex) {
            throw new IllegalStateException("The test could not write its file", ex);
        }
    }
}
