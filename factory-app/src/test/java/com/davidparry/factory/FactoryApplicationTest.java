package com.davidparry.factory;

import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.info.InfoEndpoint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.ProducerFactory;

import com.embabel.agent.core.Action;
import com.embabel.agent.core.Agent;
import com.embabel.agent.core.AgentPlatform;
import com.embabel.agent.spi.ContextRepository;
import com.embabel.agent.spi.persistence.AgentProcessSnapshotStore;

import com.davidparry.factory.adapter.azure.CosmosMemoryContainers;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ProviderModels;
import com.davidparry.factory.adapter.longterm.LongTermLearning;
import com.davidparry.factory.adapter.memory.InMemoryContexts;
import com.davidparry.factory.adapter.memory.InMemorySnapshots;
import com.davidparry.factory.adapter.obsidian.ObsidianPropositions;
import com.davidparry.factory.adapter.pass.AgentPack;
import com.davidparry.factory.adapter.pass.AgentPacks;
import com.davidparry.factory.adapter.pass.FactoryPass;
import com.davidparry.factory.adapter.pass.RunLearning;
import com.davidparry.factory.domain.agent.AgentId;
import com.mongodb.client.MongoClient;

import static org.assertj.core.api.Assertions.assertThat;

/** The application boots on the local profile with every module packaged, and builds only what it uses. */
@SpringBootTest
class FactoryApplicationTest {

    @Autowired
    private AgentPlatform platform;

    @Autowired
    private ApplicationContext context;

    @Test
    void theFactoryPassIsDeployedAndEveryPackLoaded() {
        Agent pass = this.platform.agents().stream()
                .filter(agent -> agent.getName().equals(FactoryPass.NAME))
                .findFirst()
                .orElseThrow();

        assertThat(pass.getActions()).extracting(Action::getName).contains(FactoryPass.class.getName() + ".judge",
                FactoryPass.class.getName() + ".design");
        assertThat(this.context.getBean(AgentPacks.class).all()).extracting(AgentPack::id).containsExactlyInAnyOrder(
                AgentId.READINESS, AgentId.DESIGN_COMPONENTS, AgentId.DESIGN_RISKS, AgentId.DESIGN_TASK_PLAN,
                AgentId.TRACEABILITY, AgentId.DESIGN_TECHNICAL, AgentId.IMPROVEMENT_TRIAGE,
                AgentId.IMPROVEMENT_DRAFT, AgentId.IMPROVEMENT_REVIEW);
    }

    /**
     * Every provider builds its models together, without Anthropic or Ollama needing to be
     * reachable for the context to start, or modeljars loading a model.
     */
    @Test
    void everyProviderIsAvailableSimultaneously() {
        assertThat(this.context.getBeanProvider(ProviderModels.class).stream()).extracting(ProviderModels::provider)
                .containsExactlyInAnyOrder(ModelProvider.OPENAI, ModelProvider.ANTHROPIC, ModelProvider.OLLAMA,
                        ModelProvider.MODELJARS);
    }

    @Test
    void springAiChatMemoryIsNotConfiguredBecauseRunsRememberOnTheBlackboard() {
        assertThat(this.context.getBeanNamesForType(ChatMemory.class)).isEmpty();
        assertThat(this.context.getBeanNamesForType(ChatMemoryRepository.class)).isEmpty();
    }

    @Test
    void aCompletedRunLeavesWhatItLearnedInLongTermMemory() {
        assertThat(this.context.getBean(RunLearning.class)).isInstanceOf(LongTermLearning.class);
    }

    /**
     * jdbc, kafka, mongodb, redis, azure and obsidian are packaged but no component uses them, so
     * their clients are never built and no vault is opened.
     */
    @Test
    void aPackagedModuleNoComponentUsesOpensNoConnection() {
        assertThat(this.context.getBeanNamesForType(DataSource.class)).isEmpty();
        assertThat(this.context.getBeanNamesForType(Flyway.class)).isEmpty();
        assertThat(this.context.getBeanNamesForType(KafkaAdmin.class)).isEmpty();
        assertThat(this.context.getBeanNamesForType(ProducerFactory.class)).isEmpty();
        assertThat(this.context.getBeanNamesForType(RedisConnectionFactory.class)).isEmpty();
        assertThat(this.context.getBeanNamesForType(MongoClient.class)).isEmpty();
        assertThat(this.context.getBeanNamesForType(CosmosMemoryContainers.class)).isEmpty();
        assertThat(this.context.getBeanNamesForType(ObsidianPropositions.class)).isEmpty();
    }

    @Test
    void onTheLocalProfileRunsAndContextsStayInTheProcess() {
        assertThat(this.context.getBean(AgentProcessSnapshotStore.class)).isInstanceOf(InMemorySnapshots.class);
        assertThat(this.context.getBean(ContextRepository.class)).isInstanceOf(InMemoryContexts.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void theInfoEndpointNamesThePackagedModulesAndEachComponentsBackend() {
        Map<String, Object> factory = (Map<String, Object>) this.context.getBean(InfoEndpoint.class).info().get("factory");

        assertThat((List<String>) factory.get("modules")).containsExactly("aws", "azure", "gcp", "jdbc", "kafka",
                "modeljars", "mongodb", "obsidian", "redis");
        assertThat((Map<String, Object>) factory.get("backends")).as("no profile moves memory out of the process")
                .containsEntry("board", "memory")
                .containsEntry("context", "memory")
                .containsEntry("long-term", "memory")
                .containsEntry("spend", "memory")
                .containsEntry("messages", "local")
                .containsEntry("events", List.of())
                .containsEntry("screen", "phrases")
                .containsEntry("improvement", "memory")
                .doesNotContainKey("locks");
    }
}
