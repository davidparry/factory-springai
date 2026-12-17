package com.davidparry.factory.adapter.mongodb;

import java.time.Clock;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.data.mongodb.autoconfigure.DataMongoAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.data.mongodb.MongoDatabaseFactory;

import com.davidparry.factory.adapter.memory.LeaseContextLocks;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryStore;

/**
 * The MongoDB adapters for each memory part whose backend is {@code mongodb}, on the database Boot
 * connects to from {@code spring.mongodb.*}. The collections and indexes are created before any
 * adapter is handed out. No transaction manager is registered, so one for a JDBC part is left alone.
 */
@AutoConfiguration(after = DataMongoAutoConfiguration.class)
@ConditionalOnBackend("mongodb")
@EnableConfigurationProperties(MongoBackendProperties.class)
public class MongoMemoryAutoConfiguration {

    @Bean
    MongoMemoryCollections mongoMemoryCollections(MongoDatabaseFactory mongoDatabaseFactory) {
        MongoMemoryCollections collections = new MongoMemoryCollections(mongoDatabaseFactory);
        collections.ensure();
        return collections;
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.BOARD, value = "mongodb")
    MemoryStore mongoMemoryStore(MongoMemoryCollections collections, Clock clock) {
        return new MongoMemoryStore(collections, clock);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "mongodb")
    ContextRepository mongoContextRepository(MongoMemoryCollections collections) {
        return new MongoContextRepository(collections);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "mongodb")
    PropositionRepository mongoPropositionRepository(MongoMemoryCollections collections) {
        return new MongoPropositionRepository(collections);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.EPISODES, value = "mongodb")
    EpisodeRepository mongoEpisodeRepository(MongoMemoryCollections collections) {
        return new MongoEpisodeRepository(collections);
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnBackend(component = BackendComponent.LOCKS, value = "mongodb")
    LeaseContextLocks mongoContextLocks(MongoMemoryCollections collections, Clock clock,
            MongoBackendProperties properties) {
        return new LeaseContextLocks(new MongoLeases(collections), clock, properties.getLockLease(), "mongodb");
    }
}
