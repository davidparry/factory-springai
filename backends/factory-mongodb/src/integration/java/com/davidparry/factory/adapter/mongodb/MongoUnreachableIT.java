package com.davidparry.factory.adapter.mongodb;

import java.time.Clock;
import java.time.Instant;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.contract.UnreachableBackendContract;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.mongodb.MongoTimeoutException;
import com.mongodb.client.MongoClient;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

    @Override
    protected EpisodeRepository unreachableEpisodes() {
        return new MongoEpisodeRepository(COLLECTIONS);
    }

    @Test
    void aLeaseThatCannotReachTheServerFailsRatherThanReadingAsTaken() {
        Instant now = Instant.parse("2026-10-01T00:00:00Z");

        assertThatThrownBy(() -> new MongoLeases(COLLECTIONS).take(new ContextId("product:billing"), "worker-1", now,
                now.plusSeconds(30))).isInstanceOf(MongoTimeoutException.class);
    }
}
