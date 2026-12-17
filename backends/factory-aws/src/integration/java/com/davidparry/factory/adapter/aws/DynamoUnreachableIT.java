package com.davidparry.factory.adapter.aws;

import java.time.Clock;

import org.junit.jupiter.api.AfterAll;

import com.davidparry.factory.contract.UnreachableBackendContract;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryStore;

class DynamoUnreachableIT extends UnreachableBackendContract {

    private static final DynamoMemoryTables NOWHERE = FlociAws.unreachableTables();

    @AfterAll
    static void close() {
        NOWHERE.close();
    }

    @Override
    protected MemoryStore unreachableMemoryStore() {
        return new DynamoMemoryStore(NOWHERE, Clock.systemUTC());
    }

    @Override
    protected ContextRepository unreachableContexts() {
        return new DynamoContextRepository(NOWHERE);
    }

    @Override
    protected PropositionRepository unreachablePropositions() {
        return new DynamoPropositionRepository(NOWHERE);
    }

    @Override
    protected EpisodeRepository unreachableEpisodes() {
        return new DynamoEpisodeRepository(NOWHERE);
    }
}
