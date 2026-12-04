package com.davidparry.factory.config;

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import io.micrometer.observation.ObservationRegistry;

import com.embabel.agent.anthropic.AnthropicModelFactory;
import com.embabel.agent.openai.OpenAiCompatibleModelFactory;
import com.embabel.agent.spi.LlmService;
import com.embabel.common.ai.autoconfig.ProviderInitialization;
import com.embabel.common.ai.autoconfig.RegisteredModel;
import com.embabel.common.ai.model.TokenCountEstimator;

import com.davidparry.factory.adapter.llm.AnthropicModels;
import com.davidparry.factory.adapter.llm.FactoryRoleResolver;
import com.davidparry.factory.adapter.llm.InMemorySpendStore;
import com.davidparry.factory.adapter.llm.JTokkitTokenEstimator;
import com.davidparry.factory.adapter.llm.ModelCatalog;
import com.davidparry.factory.adapter.llm.ModelCooldowns;
import com.davidparry.factory.adapter.llm.ModelEvents;
import com.davidparry.factory.adapter.llm.ModelServices;
import com.davidparry.factory.adapter.llm.ModelSettings;
import com.davidparry.factory.adapter.llm.OllamaModels;
import com.davidparry.factory.adapter.llm.OpenAiModels;
import com.davidparry.factory.adapter.llm.ProviderModels;
import com.davidparry.factory.adapter.llm.RoleStepModels;
import com.davidparry.factory.adapter.llm.SpendLedger;
import com.davidparry.factory.adapter.llm.SpendStore;
import com.davidparry.factory.adapter.longterm.LongTermLearning;
import com.davidparry.factory.adapter.pass.AgentPack;
import com.davidparry.factory.adapter.pass.AgentPacks;
import com.davidparry.factory.adapter.pass.StepFailures;
import com.davidparry.factory.adapter.pass.StepModels;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.domain.agent.ModelRole;

/**
 * The models, as Embabel calls them: an Embabel {@code LlmService} per configured model, built by
 * its provider's factory at startup and registered with Embabel, and the {@link FactoryRoleResolver}
 * that answers each agent's role with the first of its models that is neither cooling down nor over
 * budget. Anthropic and OpenAI are always configured, so a missing key fails a call and its retry
 * moves to the next model rather than failing startup; Ollama is configured from its base URL. A
 * model module, such as modeljars, adds its own {@link ProviderModels}.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ModelsProperties.class)
public class LlmConfig {

    @Bean
    ProviderModels anthropicModels(@Value("${spring.ai.anthropic.api-key:not-set}") String key,
            @Value("${spring.ai.anthropic.base-url:}") String baseUrl, ObjectProvider<ObservationRegistry> observations,
            ObjectProvider<RestClient.Builder> restClients) {
        return new AnthropicModels(new AnthropicModelFactory(key, baseUrl.isBlank() ? null : baseUrl,
                AnthropicModelFactory.VALIDATION_MODEL, observations.getIfUnique(() -> ObservationRegistry.NOOP),
                restClients));
    }

    @Bean
    ProviderModels openAiModels(@Value("${spring.ai.openai.api-key:not-set}") String key,
            @Value("${spring.ai.openai.base-url:}") String baseUrl, ObjectProvider<ObservationRegistry> observations) {
        return new OpenAiModels(new OpenAiCompatibleModelFactory(baseUrl.isBlank() ? null : baseUrl, key, null, null,
                Map.of(), observations.getIfUnique(() -> ObservationRegistry.NOOP)));
    }

    @Bean
    ProviderModels ollamaModels(@Value("${spring.ai.ollama.base-url:http://localhost:11434}") String baseUrl,
            @Value("${spring.ai.ollama.chat.keep-alive:30m}") String keepAlive,
            @Value("${spring.ai.ollama.chat.think:#{null}}") Boolean think,
            ObjectProvider<RestClient.Builder> restClients, ObjectProvider<ObservationRegistry> observations) {
        OllamaApi api = OllamaApi.builder()
                .baseUrl(baseUrl)
                .restClientBuilder(restClients.getIfAvailable(RestClient::builder))
                .build();
        return new OllamaModels(api, observations.getIfUnique(() -> ObservationRegistry.NOOP), keepAlive, think);
    }

    @Bean
    ModelCatalog modelCatalog(ModelsProperties properties) {
        return properties.catalog();
    }

    @Bean
    ModelServices modelServices(List<ProviderModels> providers, ModelsProperties properties) {
        return new ModelServices(providers, properties.prices());
    }

    /**
     * Every configured model, built through its provider's client and registered with Embabel under
     * its name, the way Embabel's provider starters register theirs. A model that cannot be built, or
     * a budgeted model with no prices, fails startup. Embabel's model provider lists them all and
     * defaults to the design role's, {@code embabel.models.default-llm}; each step's model comes from
     * {@link FactoryRoleResolver}.
     */
    @Bean
    ProviderInitialization factoryModels(ModelServices services, ModelCatalog catalog, ModelsProperties properties,
            ConfigurableBeanFactory beans, Clock clock) {
        services.requireBuildable(catalog);
        services.requirePriced(properties.budgeted());
        List<RegisteredModel> registered = new ArrayList<>();
        for (ModelSettings settings : catalog.all()) {
            LlmService<?> service = services.service(settings);
            if (!beans.containsBean(service.getName())) {
                beans.registerSingleton(service.getName(), service);
                registered.add(new RegisteredModel(service.getName(), service.getName()));
            }
        }
        return new ProviderInitialization("factory", registered, List.of(), clock.instant());
    }

    @Bean
    ModelCooldowns modelCooldowns(Clock clock, ModelsProperties properties) {
        return new ModelCooldowns(clock, properties.cooldown());
    }

    /** Spend in this process, when {@code factory.spend.backend} is {@code memory}. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.SPEND, value = "memory")
    SpendStore spendStore() {
        return new InMemorySpendStore();
    }

    @Bean
    SpendLedger spendLedger(SpendStore store, Clock clock, ModelsProperties properties) {
        return new SpendLedger(store, clock, properties.tokenBudgets(), properties.costBudgets(),
                properties.agentCostBudgets());
    }

    /** Each pack's agent id names its pack's model role, and DICE's revision runs on the decision role. */
    @Bean
    FactoryRoleResolver factoryRoleResolver(ModelCatalog catalog, AgentPacks packs, ModelServices services,
            ModelCooldowns cooldowns, SpendLedger spend) {
        Map<String, ModelRole> agents = new HashMap<>();
        for (AgentPack pack : packs.all()) {
            agents.put(pack.id().value(), pack.role());
        }
        agents.put(LongTermLearning.ROLE, ModelRole.DECISION);
        return new FactoryRoleResolver(catalog, agents, services, cooldowns, spend);
    }

    @Bean
    TokenCountEstimator<String> tokenCountEstimator() {
        return new JTokkitTokenEstimator();
    }

    @Bean
    StepModels stepModels(FactoryRoleResolver resolver, TokenCountEstimator<String> estimator) {
        return new RoleStepModels(resolver, estimator);
    }

    @Bean
    ModelEvents modelEvents(ModelCooldowns cooldowns, SpendLedger spend, AgentPacks packs) {
        return new ModelEvents(cooldowns, spend, StepFailures::classify,
                packs.all().stream().map(pack -> pack.id().value()).collect(Collectors.toSet()));
    }
}
