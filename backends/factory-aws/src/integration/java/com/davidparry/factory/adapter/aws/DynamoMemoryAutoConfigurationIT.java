package com.davidparry.factory.adapter.aws;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.spi.ContextRepository;
import com.embabel.agent.spi.persistence.AgentProcessSnapshotStore;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.llm.SpendStore;
import com.davidparry.factory.adapter.longterm.LongTermEmbeddings;
import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.adapter.memory.SnapshotIndex;
import com.davidparry.factory.config.CloudProperties;
import com.davidparry.factory.contract.ContractNames;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link DynamoMemoryAutoConfiguration} on Floci: each memory part on {@code dynamodb} gets its
 * adapter on the tables it creates, and spend on DynamoDB alone creates none of them.
 */
class DynamoMemoryAutoConfigurationIT {

    private final ApplicationContextRunner contexts = new ApplicationContextRunner()
            .withUserConfiguration(CoreBeans.class)
            .withConfiguration(AutoConfigurations.of(AwsAutoConfiguration.class, DynamoMemoryAutoConfiguration.class));

    /**
     * Puts every memory part on {@code dynamodb} and checks that each gets its DynamoDB adapter, that
     * {@link DynamoMemoryProperties} binds the table prefix, and that a context is kept.
     */
    @Test
    void everyMemoryPartOnDynamodbGetsItsAdapter() {
        String prefix = ContractNames.unique("config");
        this.contexts.withPropertyValues(onFloci("factory.memory.backend=dynamodb",
                "factory.dynamodb.table-prefix=" + prefix)).run(context -> {
                    assertThat(context.getBean(AgentProcessSnapshotStore.class)).isInstanceOf(CheckedSnapshots.class);
                    assertThat(context.getBean(SnapshotIndex.class)).isSameAs(context.getBean(CheckedSnapshots.class));
                    assertThat(context.getBean(ContextRepository.class)).isInstanceOf(CheckedContexts.class);
                    assertThat(context.getBean(PropositionRepository.class)).isInstanceOf(DynamoPropositions.class);
                    assertThat(context.getBean(DynamoMemoryTables.class).snapshots()).isEqualTo(prefix + "-snapshots");

                    ContextRepository contexts = context.getBean(ContextRepository.class);
                    contexts.createWithId("dynamodb-config");
                    assertThat(contexts.findById("dynamodb-config")).isNotNull();
                });
    }

    @Test
    void onePartOnDynamodbLeavesTheOthersToTheirBackends() {
        this.contexts.withPropertyValues(onFloci("factory.memory.board.backend=dynamodb",
                "factory.dynamodb.table-prefix=" + ContractNames.unique("config")))
                .run(context -> assertThat(context)
                        .hasSingleBean(CheckedSnapshots.class)
                        .doesNotHaveBean(ContextRepository.class)
                        .doesNotHaveBean(PropositionRepository.class));
    }

    @Test
    void spendOnDynamodbAloneCreatesNoMemoryTables() {
        this.contexts.withPropertyValues(onFloci("factory.spend.backend=dynamodb")).run(context -> assertThat(context)
                .hasSingleBean(SpendStore.class)
                .doesNotHaveBean(DynamoMemoryTables.class)
                .doesNotHaveBean(AgentProcessSnapshotStore.class));
    }

    @Test
    void aSecondInstanceStartsOnTheTablesTheFirstCreated() {
        String[] properties = onFloci("factory.memory.backend=dynamodb",
                "factory.dynamodb.table-prefix=" + ContractNames.unique("config"));
        this.contexts.withPropertyValues(properties)
                .run(first -> first.getBean(ContextRepository.class).createWithId("dynamodb-restart"));
        this.contexts.withPropertyValues(properties).run(second -> assertThat(
                second.getBean(ContextRepository.class).findById("dynamodb-restart")).isNotNull());
    }

    @Test
    void otherBackendsLeaveTheModuleOut() {
        this.contexts.run(context -> assertThat(context).hasNotFailed()
                .doesNotHaveBean(DynamoMemoryProperties.class)
                .doesNotHaveBean(DynamoMemoryTables.class)
                .doesNotHaveBean(AgentProcessSnapshotStore.class));
    }

    private static String[] onFloci(String... properties) {
        AwsEndpoint floci = FlociAws.endpoint();
        return Stream.concat(Stream.of(properties), Stream.of(
                "factory.aws.endpoint=" + floci.endpoint(),
                "factory.aws.region=" + floci.region(),
                "factory.aws.access-key=" + floci.accessKey(),
                "factory.aws.secret-key=" + floci.secretKey())).toArray(String[]::new);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(CloudProperties.class)
    static class CoreBeans {

        @Bean
        ContextCodec contextCodec() {
            return new ContextCodec(JsonMapper.builder().build());
        }

        @Bean
        LongTermEmbeddings longTermEmbeddings() {
            return LongTermEmbeddings.none();
        }
    }
}
