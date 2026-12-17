package com.davidparry.factory.adapter.aws;

import java.time.Clock;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.davidparry.factory.adapter.llm.SpendStore;
import com.davidparry.factory.adapter.memory.LeaseContextLocks;
import com.davidparry.factory.config.CloudProperties;
import com.davidparry.factory.contract.ContractNames;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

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
     * {@link DynamoMemoryProperties} binds the table prefix and lock lease, and that the board takes
     * an append.
     */
    @Test
    void everyMemoryPartOnDynamodbGetsItsAdapter() {
        String prefix = ContractNames.unique("config");
        this.contexts.withPropertyValues(onFloci("factory.memory.backend=dynamodb",
                "factory.memory.episodes.backend=dynamodb", "factory.dynamodb.table-prefix=" + prefix,
                "factory.dynamodb.lock-lease=10s")).run(context -> {
                    assertThat(context.getBean(MemoryStore.class)).isInstanceOf(DynamoMemoryStore.class);
                    assertThat(context.getBean(ContextRepository.class)).isInstanceOf(DynamoContextRepository.class);
                    assertThat(context.getBean(PropositionRepository.class))
                            .isInstanceOf(DynamoPropositionRepository.class);
                    assertThat(context.getBean(EpisodeRepository.class)).isInstanceOf(DynamoEpisodeRepository.class);
                    assertThat(context.getBean(ContextLocks.class)).isInstanceOf(LeaseContextLocks.class);
                    assertThat(context.getBean(DynamoMemoryProperties.class).getLockLease()).hasSeconds(10);
                    assertThat(context.getBean(DynamoMemoryTables.class).board()).isEqualTo(prefix + "-board");

                    WorkId work = new WorkId("dynamodb-config");
                    MemoryStore board = context.getBean(MemoryStore.class);
                    board.append(work, board.head(work), Producer.human(),
                            List.of(new NewEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR")));
                    assertThat(board.history(work)).isNotEmpty();
                });
    }

    @Test
    void onePartOnDynamodbLeavesTheOthersToTheirBackends() {
        this.contexts.withPropertyValues(onFloci("factory.memory.board.backend=dynamodb",
                "factory.dynamodb.table-prefix=" + ContractNames.unique("config")))
                .run(context -> assertThat(context)
                        .hasSingleBean(DynamoMemoryStore.class)
                        .doesNotHaveBean(ContextRepository.class)
                        .doesNotHaveBean(PropositionRepository.class)
                        .doesNotHaveBean(ContextLocks.class)
                        .doesNotHaveBean(EpisodeRepository.class));
    }

    @Test
    void episodesOnDynamodbAloneCreateTheTablesTheyNeed() {
        this.contexts.withPropertyValues(onFloci("factory.memory.episodes.backend=dynamodb",
                "factory.dynamodb.table-prefix=" + ContractNames.unique("config")))
                .run(context -> assertThat(context)
                        .hasSingleBean(DynamoEpisodeRepository.class)
                        .hasSingleBean(DynamoMemoryTables.class)
                        .doesNotHaveBean(MemoryStore.class));
    }

    @Test
    void spendOnDynamodbAloneCreatesNoMemoryTables() {
        this.contexts.withPropertyValues(onFloci("factory.spend.backend=dynamodb")).run(context -> assertThat(context)
                .hasSingleBean(SpendStore.class)
                .doesNotHaveBean(DynamoMemoryTables.class)
                .doesNotHaveBean(MemoryStore.class));
    }

    @Test
    void aSecondInstanceStartsOnTheTablesTheFirstCreated() {
        String[] properties = onFloci("factory.memory.backend=dynamodb",
                "factory.dynamodb.table-prefix=" + ContractNames.unique("config"));
        WorkId work = new WorkId("dynamodb-restart");
        this.contexts.withPropertyValues(properties).run(first -> {
            MemoryStore board = first.getBean(MemoryStore.class);
            board.append(work, 0, Producer.human(),
                    List.of(new NewEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR")));
        });

        this.contexts.withPropertyValues(properties)
                .run(second -> assertThat(second.getBean(MemoryStore.class).head(work)).isEqualTo(1));
    }

    @Test
    void otherBackendsLeaveTheModuleOut() {
        this.contexts.run(context -> assertThat(context).hasNotFailed()
                .doesNotHaveBean(DynamoMemoryProperties.class)
                .doesNotHaveBean(DynamoMemoryTables.class)
                .doesNotHaveBean(MemoryStore.class));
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
        Clock clock() {
            return Clock.systemUTC();
        }
    }
}
