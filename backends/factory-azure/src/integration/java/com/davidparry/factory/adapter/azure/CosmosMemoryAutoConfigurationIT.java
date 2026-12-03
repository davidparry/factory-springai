package com.davidparry.factory.adapter.azure;

import java.io.PrintWriter;
import java.io.StringWriter;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.spi.ContextRepository;
import com.embabel.agent.spi.persistence.AgentProcessSnapshotStore;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.longterm.LongTermEmbeddings;
import com.davidparry.factory.adapter.memory.CheckedContexts;
import com.davidparry.factory.adapter.memory.CheckedSnapshots;
import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.adapter.memory.SnapshotIndex;
import com.davidparry.factory.contract.ContractNames;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * {@link CosmosMemoryAutoConfiguration} on Floci: each memory part on {@code cosmos} gets its
 * adapter on the containers it creates, and the account is never read from configuration.
 */
class CosmosMemoryAutoConfigurationIT {

    private final ApplicationContextRunner contexts = new ApplicationContextRunner()
            .withUserConfiguration(CoreBeans.class)
            .withConfiguration(AutoConfigurations.of(CosmosMemoryAutoConfiguration.class));

    @Test
    void everyMemoryPartOnCosmosGetsItsAdapter() {
        String database = ContractNames.unique("config");
        this.contexts.withBean(CosmosAccount.class, FlociAzure::account)
                .withPropertyValues("factory.memory.backend=cosmos", "factory.cosmos.database=" + database)
                .run(context -> {
                    assertThat(context.getBean(AgentProcessSnapshotStore.class)).isInstanceOf(CheckedSnapshots.class);
                    assertThat(context.getBean(SnapshotIndex.class)).isSameAs(context.getBean(CheckedSnapshots.class));
                    assertThat(context.getBean(ContextRepository.class)).isInstanceOf(CheckedContexts.class);
                    assertThat(context.getBean(PropositionRepository.class)).isInstanceOf(CosmosPropositions.class);
                    assertThat(context.getBean(CosmosMemoryContainers.class).name()).isEqualTo(database);

                    ContextRepository contexts = context.getBean(ContextRepository.class);
                    contexts.createWithId("cosmos-config");
                    assertThat(contexts.findById("cosmos-config")).isNotNull();
                });
    }

    @Test
    void onePartOnCosmosLeavesTheOthersToTheirBackends() {
        this.contexts.withBean(CosmosAccount.class, FlociAzure::account)
                .withPropertyValues("factory.memory.board.backend=cosmos",
                        "factory.cosmos.database=" + ContractNames.unique("config"))
                .run(context -> assertThat(context)
                        .hasSingleBean(CheckedSnapshots.class)
                        .doesNotHaveBean(ContextRepository.class)
                        .doesNotHaveBean(PropositionRepository.class));
    }

    @Test
    void anAccountInConfigurationIsNotReadAndStartupSaysWhereItGoes() {
        assumeTrue(System.getenv(CosmosAccount.ENDPOINT) == null, "this environment names a Cosmos DB account");
        this.contexts.withPropertyValues("factory.memory.backend=cosmos", "factory.cosmos.endpoint=http://localhost:1",
                "factory.cosmos.key=S0VZX0lOX1lBTUw=", "azure.cosmos.endpoint=http://localhost:1",
                "azure.cosmos.key=S0VZX0lOX1lBTUw=").run(context -> assertThat(context).hasFailed()
                        .getFailure()
                        .rootCause()
                        .hasMessageContaining(CosmosAccount.ENDPOINT)
                        .hasMessageContaining(CosmosAccount.KEY)
                        .hasMessageContaining("environment"));
    }

    @Test
    void anAccountThatCannotBeReachedFailsStartupWithoutItsKey() {
        String key = "S0VZX1RIQVRfTVVTVF9OT1RfTEVBSw==";
        this.contexts.withBean(CosmosAccount.class, () -> new CosmosAccount("https://localhost:1", key))
                .withPropertyValues("factory.memory.backend=cosmos")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure()).hasStackTraceContaining("could not be reached")
                            .hasStackTraceContaining("https://localhost:1");
                    assertThat(stackTrace(context.getStartupFailure())).doesNotContain(key);
                });
    }

    @Test
    void otherBackendsLeaveTheModuleOut() {
        this.contexts.run(context -> assertThat(context).hasNotFailed()
                .doesNotHaveBean(CosmosMemoryProperties.class)
                .doesNotHaveBean(CosmosAccount.class)
                .doesNotHaveBean(CosmosMemoryContainers.class)
                .doesNotHaveBean(AgentProcessSnapshotStore.class));
    }

    private static String stackTrace(Throwable failure) {
        StringWriter written = new StringWriter();
        failure.printStackTrace(new PrintWriter(written));
        return written.toString();
    }

    @Configuration(proxyBeanMethods = false)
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
