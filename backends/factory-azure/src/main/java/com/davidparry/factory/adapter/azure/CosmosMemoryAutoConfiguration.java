package com.davidparry.factory.adapter.azure;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import com.embabel.agent.spi.ContextRepository;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.longterm.LongTermEmbeddings;
import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;

/**
 * The Cosmos DB adapters for each memory part whose backend is {@code cosmos}. The account comes
 * from {@code AZURE_COSMOS_ENDPOINT} and {@code AZURE_COSMOS_KEY} in the environment, and the
 * database and containers are created before any adapter is handed out.
 */
@AutoConfiguration
@ConditionalOnBackend(value = "cosmos", component = { BackendComponent.BOARD, BackendComponent.CONTEXT,
        BackendComponent.LONG_TERM })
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

    /** Runs' snapshots, which Embabel restores a run from, and the index of those waiting. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.BOARD, value = "cosmos")
    CheckedSnapshots cosmosSnapshots(CosmosMemoryContainers containers) {
        return CheckedSnapshots.of(new CosmosSnapshots(containers));
    }

    @Bean
    @Primary
    @ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "cosmos")
    ContextRepository cosmosContexts(CosmosMemoryContainers containers, ContextCodec codec) {
        return new CheckedContexts(new CosmosContexts(containers, codec));
    }

    /** Long-term memory's DICE propositions, embedded with Embabel's default embedding model. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "cosmos")
    PropositionRepository cosmosPropositions(CosmosMemoryContainers containers, LongTermEmbeddings embeddings) {
        return new CosmosPropositions(containers, embeddings.service());
    }
}
