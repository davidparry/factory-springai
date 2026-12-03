package com.davidparry.factory.adapter.obsidian;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;

import org.junit.jupiter.api.io.TempDir;

import com.embabel.agent.spi.ContextRepository;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.contract.UnreachableBackendContract;

/** A vault whose path runs through a regular file, so no folder can ever be made there. */
class ObsidianUnreachableIT extends UnreachableBackendContract {

    @TempDir
    static Path root;

    @Override
    protected CheckedSnapshots unreachableSnapshots() {
        return null;
    }

    @Override
    protected ContextRepository unreachableContexts() {
        return null;
    }

    @Override
    protected PropositionRepository unreachablePropositions() {
        try {
            Path file = Files.writeString(root.resolve("not-a-folder"), "a file where the vault should be");
            return new ObsidianPropositions(file.resolve("vault").resolve("factory"), null, Clock.systemUTC());
        }
        catch (IOException ex) {
            throw new IllegalStateException("The test could not write its file", ex);
        }
    }
}
