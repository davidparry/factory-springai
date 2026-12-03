package com.davidparry.factory.adapter.mongodb;

import org.junit.jupiter.api.AfterAll;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.spi.ContextRepository;
import com.embabel.dice.proposition.PropositionRepository;
import com.mongodb.client.MongoClient;

import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.contract.UnreachableBackendContract;

class MongoUnreachableIT extends UnreachableBackendContract {

    private static final MongoClient NOWHERE = MongoServer.unreachable();

    private static final MongoMemoryCollections COLLECTIONS = MongoServer.collections(NOWHERE);

    @AfterAll
    static void close() {
        NOWHERE.close();
    }

    @Override
    protected CheckedSnapshots unreachableSnapshots() {
        return CheckedSnapshots.of(new MongoSnapshots(COLLECTIONS));
    }

    @Override
    protected ContextRepository unreachableContexts() {
        return new CheckedContexts(new MongoContexts(COLLECTIONS, new ContextCodec(JsonMapper.builder().build())));
    }

    @Override
    protected PropositionRepository unreachablePropositions() {
        return new MongoPropositions(COLLECTIONS, null);
    }
}
