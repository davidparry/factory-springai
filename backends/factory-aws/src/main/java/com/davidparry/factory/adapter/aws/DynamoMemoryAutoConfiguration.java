package com.davidparry.factory.adapter.aws;

import org.springframework.boot.autoconfigure.AutoConfiguration;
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
 * The DynamoDB adapters for each memory part whose backend is {@code dynamodb}, on the endpoint
 * {@code factory.aws} names. The tables are created before any adapter is handed out; spend on
 * {@code dynamodb} alone creates none of them.
 */
@AutoConfiguration
@ConditionalOnBackend(value = "dynamodb", component = { BackendComponent.BOARD, BackendComponent.CONTEXT,
        BackendComponent.LONG_TERM })
@EnableConfigurationProperties({ AwsProperties.class, DynamoMemoryProperties.class })
public class DynamoMemoryAutoConfiguration {

    @Bean(destroyMethod = "close")
    DynamoMemoryTables dynamoMemoryTables(AwsProperties aws, DynamoMemoryProperties properties) {
        return DynamoMemoryTables.open(aws.endpoint(), properties.getTablePrefix());
    }

    /** Runs' snapshots, which Embabel restores a run from, and the index of those waiting. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.BOARD, value = "dynamodb")
    CheckedSnapshots dynamoSnapshots(DynamoMemoryTables tables) {
        return CheckedSnapshots.of(new DynamoSnapshots(tables));
    }

    @Bean
    @Primary
    @ConditionalOnBackend(component = BackendComponent.CONTEXT, value = "dynamodb")
    ContextRepository dynamoContexts(DynamoMemoryTables tables, ContextCodec codec) {
        return new CheckedContexts(new DynamoContexts(tables, codec));
    }

    /** Long-term memory's DICE propositions, embedded with Embabel's default embedding model. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.LONG_TERM, value = "dynamodb")
    PropositionRepository dynamoPropositions(DynamoMemoryTables tables, LongTermEmbeddings embeddings) {
        return new DynamoPropositions(tables, embeddings.service());
    }
}
