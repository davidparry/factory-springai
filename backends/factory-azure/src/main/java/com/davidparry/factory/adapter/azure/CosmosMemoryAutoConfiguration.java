package com.davidparry.factory.adapter.azure;

import java.time.Clock;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import com.davidparry.factory.adapter.memory.LeaseContextLocks;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryStore;

/**
 * The Cosmos DB adapters for each memory part whose backend is {@code cosmos}. The account comes
 * from {@code AZURE_COSMOS_ENDPOINT} and {@code AZURE_COSMOS_KEY} in the environment, and the
 * database and containers are created before any adapter is handed out.
 */
@AutoConfiguration
@ConditionalOnBackend(value = "cosmos", component = { BackendComponent.BOARD, BackendComponent.CONTEXT,
        BackendComponent.LONG_TERM, BackendComponent.LOCKS, BackendComponent.EPISODES })
@EnableConfigurationProperties(CosmosMemoryProperties.class)
public class CosmosMemoryAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    CosmosAccount cosmosAccount() {
        return CosmosAccount.fromEnvironment(System.getenv());
    }

    @Bean(destroyMethod = "close")
    CosmosMemoryContainers cosmosMemoryContainers(CosmosAccount account, CosmosMemoryProperties properties) {
        return CosmosMemoryContainers.open(account, properties.getDatabase());
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.BOARD, value = "cosmos")
    MemoryStore cosmosMemoryStore(CosmosMemoryContainers containers, Clock clock) {
        return new CosmosMemoryStore(containers, clock);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "cosmos")
    ContextRepository cosmosContextRepository(CosmosMemoryContainers containers) {
        return new CosmosContextRepository(containers);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "cosmos")
    PropositionRepository cosmosPropositionRepository(CosmosMemoryContainers containers) {
        return new CosmosPropositionRepository(containers);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.EPISODES, value = "cosmos")
    EpisodeRepository cosmosEpisodeRepository(CosmosMemoryContainers containers) {
        return new CosmosEpisodeRepository(containers);
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnBackend(component = BackendComponent.LOCKS, value = "cosmos")
    LeaseContextLocks cosmosContextLocks(CosmosMemoryContainers containers, Clock clock,
            CosmosMemoryProperties properties) {
        return new LeaseContextLocks(new CosmosLeases(containers, clock), clock, properties.getLockLease(), "cosmos");
    }
}
