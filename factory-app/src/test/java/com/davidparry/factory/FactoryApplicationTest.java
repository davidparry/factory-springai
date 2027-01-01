package com.davidparry.factory;

import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.mcp.ToolContextToMcpMetaConverter;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.info.InfoEndpoint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.ProducerFactory;

import com.davidparry.factory.adapter.agent.CanarySignals;
import com.davidparry.factory.adapter.agent.FactoryMcpMetaConverter;
import com.davidparry.factory.adapter.agent.ReadinessCanary;
import com.davidparry.factory.adapter.azure.CosmosMemoryContainers;
import com.davidparry.factory.adapter.llm.ChatModelRegistry;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.memory.ObservedMemoryStore;
import com.davidparry.factory.adapter.messages.IntakePoller;
import com.davidparry.factory.adapter.obsidian.ObsidianPropositionRepository;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.HumanRulebook;
import com.davidparry.factory.domain.delivery.DeliveryBrief;
import com.davidparry.factory.domain.delivery.DeliveryReview;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.design.ComponentBrief;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.domain.run.ContextRunMemory;
import com.davidparry.factory.domain.run.LongTermRunMemory;
import com.davidparry.factory.domain.run.RunMemory;
import com.davidparry.factory.domain.testing.RedFailureReview;
import com.davidparry.factory.intake.IntakeController;
import com.davidparry.factory.testsupport.FixtureHumanRules;
import com.mongodb.client.MongoClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FactoryApplicationTest {

    @Autowired
    private AgentCatalog catalog;

    @Autowired
    private ChatModelRegistry registry;

    @Autowired
    private ApplicationContext context;

    @Test
    void contextLoadsWithATypedAgentPerTask() {
        Agent<RequirementsDocument, ReadinessVerdict> readiness = this.catalog.require(AgentId.READINESS,
                RequirementsDocument.class, ReadinessVerdict.class);
        Agent<ComponentBrief, ComponentDraft> design = this.catalog.require(AgentId.DESIGN_COMPONENTS,
                ComponentBrief.class, ComponentDraft.class);
        Agent<RedFailureReview, RedFailureReview.Judgment> redReview = this.catalog.require(AgentId.TESTS_RED_REVIEW,
                RedFailureReview.class, RedFailureReview.Judgment.class);

        assertThat(readiness).isNotSameAs(design);
        assertThat(redReview.id()).isEqualTo(AgentId.TESTS_RED_REVIEW);
        assertThat(this.catalog.registered()).containsExactlyInAnyOrder(AgentId.ARCHITECTURE_SURVEY, AgentId.READINESS,
                AgentId.REQUIREMENTS_CATALOG, AgentId.DESIGN_COMPONENTS, AgentId.DESIGN_RISKS,
                AgentId.DESIGN_TASK_PLAN, AgentId.TRACEABILITY, AgentId.ARCHITECTURE_DESIGN_REVIEW,
                AgentId.DESIGN_TECHNICAL, AgentId.TESTS_SETUP, AgentId.TESTS_SCENARIOS, AgentId.TESTS_UNIT,
                AgentId.TESTS_RED_REVIEW, AgentId.ARCHITECTURE_REVIEW, AgentId.DEVELOPMENT_IMPLEMENT,
                AgentId.DEVELOPMENT_VALIDATE, AgentId.ARCHITECTURE_DELIVERY_REVIEW, AgentId.MEMORY_SELECTOR,
                AgentId.QUALITY_JUDGE, AgentId.SECURITY_REVIEW, AgentId.ARCHITECTURE_SELECT);
    }

    @Test
    void deliveryHasThreeTypedAgentsAndAnUnboundBuildStep() {
        Agent<DeliveryBrief, DevelopmentDraft> development = this.catalog.require(AgentId.DEVELOPMENT_IMPLEMENT,
                DeliveryBrief.class, DevelopmentDraft.class);
        Agent<DeliveryBrief, DeliveryReview> validator = this.catalog.require(AgentId.DEVELOPMENT_VALIDATE,
                DeliveryBrief.class, DeliveryReview.class);
        Agent<DeliveryBrief, DeliveryReview> architect = this.catalog.require(AgentId.ARCHITECTURE_DELIVERY_REVIEW,
                DeliveryBrief.class, DeliveryReview.class);

        assertThat(development.id()).isEqualTo(AgentId.DEVELOPMENT_IMPLEMENT);
        assertThat(validator).isNotSameAs(architect);
        assertThat(this.catalog.registered()).doesNotContain(AgentId.BUILD_CHECK);
    }

    @Test
    void theAlternativeHitlPacksStayIsolatedFromTheShippedDeliveryRule() {
        FixtureHumanRules fixtures = new FixtureHumanRules();
        fixtures.ask(AgentId.ARCHITECTURE_DESIGN_REVIEW);

        assertThat(fixtures.rules(AgentId.ARCHITECTURE_DESIGN_REVIEW).review()).hasSize(1);
        assertThat(fixtures.rules(AgentId.DEVELOPMENT_IMPLEMENT).isEmpty()).isTrue();
        assertThat(this.context.getBean(HumanRulebook.class).rules(AgentId.DEVELOPMENT_IMPLEMENT).review()).hasSize(1);
    }

    /**
     * The whole point of the multi-provider wiring: every provider auto-configures together, without
     * Anthropic or Ollama needing to be reachable for the context to start, or modeljars loading a
     * model.
     */
    @Test
    void everyProviderIsAvailableSimultaneously() {
        assertThat(this.registry.available()).containsExactlyInAnyOrder(ModelProvider.OPENAI, ModelProvider.ANTHROPIC,
                ModelProvider.OLLAMA, ModelProvider.MODELJARS);
    }

    @Test
    void mcpCallsUseTheFactoryMetaConverter() {
        assertThat(this.context.getBean(ToolContextToMcpMetaConverter.class)).isInstanceOf(FactoryMcpMetaConverter.class);
    }

    /**
     * Declaring our own {@code ChatClient.Builder} is what lets several providers coexist, and it
     * works only because Spring AI's builder bean is the one piece that backs off. If someone
     * reaches for {@code spring.ai.chat.client.enabled=false} instead, the whole auto-configuration
     * goes, taking the tool-call limits with it. This fails if that ever happens.
     */
    @Test
    void theToolCallingAdvisorIsStillAutoConfigured() {
        assertThat(this.context.getBeanNamesForType(ToolCallingAdvisor.Builder.class)).isNotEmpty();
    }

    @Test
    void springAiChatMemoryIsNotConfiguredBecauseAgentsRememberOnTheBoard() {
        assertThat(this.context.getBeanNamesForType(ChatMemory.class)).isEmpty();
        assertThat(this.context.getBeanNamesForType(ChatMemoryRepository.class)).isEmpty();
    }

    @Test
    void aCompletedRunPromotesItsContextsBeforeItsLongTermMemoryLearns() {
        assertThat(this.context.getBeanProvider(RunMemory.class).orderedStream())
                .extracting(Object::getClass)
                .containsExactly(ContextRunMemory.class, LongTermRunMemory.class);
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
        assertThat(this.context.getBeanNamesForType(ObsidianPropositionRepository.class)).isEmpty();
    }

    /** Nothing outside the process can queue work, and nothing drains the local queue, until it is enabled. */
    @Test
    void theIntakeEndpointsAndTheirPollerAreOffByDefault() {
        assertThat(this.context.getBeanNamesForType(IntakeController.class)).isEmpty();
        assertThat(this.context.getBeanNamesForType(IntakePoller.class)).isEmpty();
    }

    /** The canary spends tokens on readiness's models, so it hears the factory's calls but checks nothing until enabled. */
    @Test
    void theReadinessCanaryIsOffByDefault() {
        ReadinessCanary canary = this.context.getBean(ReadinessCanary.class);

        assertThat(canary.isAutoStartup()).isFalse();
        assertThat(canary.isRunning()).isFalse();
        assertThat(this.context.getBeanProvider(AgentObserver.class).stream())
                .anySatisfy(observer -> assertThat(observer).isInstanceOf(CanarySignals.class));
    }

    @Test
    void theBoardStoreIsObservedWhicheverBackendBuiltIt() {
        assertThat(this.context.getBean(MemoryStore.class)).isInstanceOf(ObservedMemoryStore.class);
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
                .containsEntry("locks", "memory")
                .containsEntry("spend", "memory")
                .containsEntry("messages", "local")
                .containsEntry("events", List.of())
                .containsEntry("screen", "phrases")
                .containsEntry("improvement", "memory")
                .containsEntry("episodes", "memory");
    }
}
