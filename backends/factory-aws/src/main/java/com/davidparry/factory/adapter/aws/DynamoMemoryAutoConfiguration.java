package com.davidparry.factory.adapter.aws;

import java.time.Clock;

import org.springframework.boot.autoconfigure.AutoConfiguration;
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
 * The DynamoDB adapters for each memory part whose backend is {@code dynamodb}, on the endpoint
 * {@code factory.aws} names. The tables are created before any adapter is handed out; spend on
 * {@code dynamodb} alone creates none of them.
 */
@AutoConfiguration
@ConditionalOnBackend(value = "dynamodb", component = { BackendComponent.BOARD, BackendComponent.CONTEXT,
        BackendComponent.LONG_TERM, BackendComponent.LOCKS, BackendComponent.EPISODES })
@EnableConfigurationProperties({ AwsProperties.class, DynamoMemoryProperties.class })
public class DynamoMemoryAutoConfiguration {

    @Bean(destroyMethod = "close")
    DynamoMemoryTables dynamoMemoryTables(AwsProperties aws, DynamoMemoryProperties properties) {
        return DynamoMemoryTables.open(aws.endpoint(), properties.getTablePrefix());
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.BOARD, value = "dynamodb")
    MemoryStore dynamoMemoryStore(DynamoMemoryTables tables, Clock clock) {
        return new DynamoMemoryStore(tables, clock);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "dynamodb")
    ContextRepository dynamoContextRepository(DynamoMemoryTables tables) {
        return new DynamoContextRepository(tables);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "dynamodb")
    PropositionRepository dynamoPropositionRepository(DynamoMemoryTables tables) {
        return new DynamoPropositionRepository(tables);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.EPISODES, value = "dynamodb")
    EpisodeRepository dynamoEpisodeRepository(DynamoMemoryTables tables) {
        return new DynamoEpisodeRepository(tables);
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnBackend(component = BackendComponent.LOCKS, value = "dynamodb")
    LeaseContextLocks dynamoContextLocks(DynamoMemoryTables tables, Clock clock, DynamoMemoryProperties properties) {
        return new LeaseContextLocks(new DynamoLeases(tables), clock, properties.getLockLease(), "dynamodb");
    }
}
