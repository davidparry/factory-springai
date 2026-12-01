package com.davidparry.factory.adapter.mongodb;

import java.time.Clock;

import org.junit.jupiter.api.AfterAll;

import com.davidparry.factory.contract.UnreachableBackendContract;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.mongodb.client.MongoClient;

class MongoUnreachableIT extends UnreachableBackendContract {

    private static final MongoClient NOWHERE = MongoServer.unreachable();

    private static final MongoMemoryCollections COLLECTIONS = MongoServer.collections(NOWHERE);

    @AfterAll
    static void close() {
        NOWHERE.close();
    }

    @Override
    protected MemoryStore unreachableMemoryStore() {
        return new MongoMemoryStore(COLLECTIONS, Clock.systemUTC());
    }

    @Override
    protected ContextRepository unreachableContexts() {
        return new MongoContextRepository(COLLECTIONS);
    }

    @Override
    protected PropositionRepository unreachablePropositions() {
        return new MongoPropositionRepository(COLLECTIONS);
    }
}
