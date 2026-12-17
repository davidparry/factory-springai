package com.davidparry.factory.adapter.azure;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.davidparry.factory.adapter.memory.LeaseContextLocks;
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
                .withPropertyValues("factory.memory.backend=cosmos", "factory.memory.episodes.backend=cosmos",
                        "factory.cosmos.database=" + database, "factory.cosmos.lock-lease=10s")
                .run(context -> {
                    assertThat(context.getBean(MemoryStore.class)).isInstanceOf(CosmosMemoryStore.class);
                    assertThat(context.getBean(ContextRepository.class)).isInstanceOf(CosmosContextRepository.class);
                    assertThat(context.getBean(PropositionRepository.class))
                            .isInstanceOf(CosmosPropositionRepository.class);
                    assertThat(context.getBean(EpisodeRepository.class)).isInstanceOf(CosmosEpisodeRepository.class);
                    assertThat(context.getBean(ContextLocks.class)).isInstanceOf(LeaseContextLocks.class);
                    assertThat(context.getBean(CosmosMemoryProperties.class).getLockLease()).hasSeconds(10);
                    assertThat(context.getBean(CosmosMemoryContainers.class).name()).isEqualTo(database);

                    WorkId work = new WorkId("cosmos-config");
                    MemoryStore board = context.getBean(MemoryStore.class);
                    board.append(work, board.head(work), Producer.human(),
                            List.of(new NewEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR")));
                    assertThat(board.history(work)).isNotEmpty();
                });
    }

    @Test
    void onePartOnCosmosLeavesTheOthersToTheirBackends() {
        this.contexts.withBean(CosmosAccount.class, FlociAzure::account)
                .withPropertyValues("factory.memory.board.backend=cosmos",
                        "factory.cosmos.database=" + ContractNames.unique("config"))
                .run(context -> assertThat(context)
                        .hasSingleBean(CosmosMemoryStore.class)
                        .doesNotHaveBean(ContextRepository.class)
                        .doesNotHaveBean(PropositionRepository.class)
                        .doesNotHaveBean(ContextLocks.class)
                        .doesNotHaveBean(EpisodeRepository.class));
    }

    @Test
    void episodesOnCosmosAloneGetTheirAdapter() {
        this.contexts.withBean(CosmosAccount.class, FlociAzure::account)
                .withPropertyValues("factory.memory.episodes.backend=cosmos",
                        "factory.cosmos.database=" + ContractNames.unique("config"))
                .run(context -> assertThat(context)
                        .hasSingleBean(CosmosEpisodeRepository.class)
                        .doesNotHaveBean(MemoryStore.class));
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
                .doesNotHaveBean(MemoryStore.class));
    }

    private static String stackTrace(Throwable failure) {
        StringWriter written = new StringWriter();
        failure.printStackTrace(new PrintWriter(written));
        return written.toString();
    }

    @Configuration(proxyBeanMethods = false)
    static class CoreBeans {

        @Bean
        Clock clock() {
            return Clock.systemUTC();
        }
    }
}
