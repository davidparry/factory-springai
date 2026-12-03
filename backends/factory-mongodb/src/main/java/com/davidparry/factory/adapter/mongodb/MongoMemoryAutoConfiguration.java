package com.davidparry.factory.adapter.mongodb;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.data.mongodb.autoconfigure.DataMongoAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.data.mongodb.MongoDatabaseFactory;

import com.embabel.agent.spi.ContextRepository;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.longterm.LongTermEmbeddings;
import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;

/**
 * The MongoDB adapters for each memory part whose backend is {@code mongodb}, on the database Boot
 * connects to from {@code spring.mongodb.*}. The collections and indexes are created before any
 * adapter is handed out. No transaction manager is registered, so one for a JDBC part is left alone.
 */
@AutoConfiguration(after = DataMongoAutoConfiguration.class)
@ConditionalOnBackend("mongodb")
public class MongoMemoryAutoConfiguration {

    @Bean
    MongoMemoryCollections mongoMemoryCollections(MongoDatabaseFactory mongoDatabaseFactory) {
        MongoMemoryCollections collections = new MongoMemoryCollections(mongoDatabaseFactory);
        collections.ensure();
        return collections;
    }

    /** Runs' snapshots, which Embabel restores a run from, and the index of those waiting. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.BOARD, value = "mongodb")
    CheckedSnapshots mongoSnapshots(MongoMemoryCollections collections) {
        return CheckedSnapshots.of(new MongoSnapshots(collections));
    }

    @Bean
    @Primary
    @ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "mongodb")
    ContextRepository mongoContexts(MongoMemoryCollections collections, ContextCodec codec) {
        return new CheckedContexts(new MongoContexts(collections, codec));
    }

    /** Long-term memory's DICE propositions, embedded with Embabel's default embedding model. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "mongodb")
    PropositionRepository mongoPropositions(MongoMemoryCollections collections, LongTermEmbeddings embeddings) {
        return new MongoPropositions(collections, embeddings.service());
    }
}
