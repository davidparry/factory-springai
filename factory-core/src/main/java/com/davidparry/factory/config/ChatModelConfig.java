package com.davidparry.factory.config;

import java.time.Clock;
import java.util.EnumMap;
import java.util.Map;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.core.io.ResourceLoader;

import com.davidparry.factory.adapter.agent.ContextSettings;
import com.davidparry.factory.adapter.llm.ChatModelRegistry;
import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.InMemoryTokenLedger;
import com.davidparry.factory.adapter.llm.JTokkitTokenEstimator;
import com.davidparry.factory.adapter.llm.ModelHealth;
import com.davidparry.factory.adapter.llm.ModelLimitsHealthIndicator;
import com.davidparry.factory.adapter.llm.ModelLimitsListener;
import com.davidparry.factory.adapter.llm.ModelLimitsSource;
import com.davidparry.factory.adapter.llm.ModelLimitsVerifier;
import com.davidparry.factory.adapter.llm.ModelProfiles;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelRouter;
import com.davidparry.factory.adapter.llm.Providers;
import com.davidparry.factory.adapter.llm.SpendStore;
import com.davidparry.factory.adapter.llm.StoreTokenLedger;
import com.davidparry.factory.adapter.llm.TokenEstimators;
import com.davidparry.factory.adapter.llm.TokenLedger;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.domain.agent.FailureClassifier;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.model.TokenEstimator;

/**
 * The models and the bookkeeping around them: the provider models that auto-configured, their
 * profiles and the checks against them, the router with its health and spend ledger, the token
 * estimators and the context settings. It also declares the {@link ChatClient.Builder} that makes
 * Spring AI's single-provider builder back off.
 *
 * <p>Application code does not inject {@code ChatClient}. Agents do, behind {@code AgentCatalog}.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({ ModelsProperties.class, ContextProperties.class })
public class ChatModelConfig {

    /**
     * Replaces Spring AI's auto-configured builder.
     *
     * <p>That bean takes a single {@code ChatModel} parameter, so it cannot be created once a
     * second provider is on the classpath. It is {@code @ConditionalOnMissingBean}, so declaring
     * one here makes only that bean back off. Setting {@code spring.ai.chat.client.enabled=false}
     * would have been the obvious alternative, but its {@code @ConditionalOnProperty} sits on the
     * class, so it would also remove the auto-registered {@code ToolCallingAdvisor} that the tool
     * guardrails are built on.
     *
     * <p>Prototype scope because a builder is mutable. This bean exists only to trigger the backoff;
     * agents go through {@code ChatClientAgentFactory}, not this builder.
     */
    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    ChatClient.Builder chatClientBuilder(GuardedChatClientFactory factory) {
        return factory.builderFor(factory.resolve(ModelRole.DESIGN));
    }

    /**
     * Collects whichever provider models actually auto-configured. A provider whose starter
     * configured no model is missing from the registry, and asking for it fails with a message
     * naming the providers that are present.
     */
    @Bean
    ChatModelRegistry chatModelRegistry(Providers providers) {
        Map<ModelProvider, ChatModel> models = new EnumMap<>(ModelProvider.class);
        providers.all().forEach(support -> support.chatModel().ifPresent(model -> models.put(support.provider(), model)));
        return new ChatModelRegistry(models);
    }

    /**
     * The seeds in {@code models/profiles.yml}, overridden field by field by
     * {@code factory.models.profiles}.
     */
    @Bean
    ModelProfiles modelProfiles(ModelsProperties properties, ResourceLoader resourceLoader) {
        return ModelProfiles.load(resourceLoader.getResource(ModelProfiles.SEEDS), properties.profiles());
    }

    @Bean
    ModelStartupCheck modelStartupCheck(ModelsProperties properties, ModelProfiles profiles,
            GuardedChatClientFactory factory) {
        return new ModelStartupCheck(properties, profiles, factory);
    }

    /**
     * Asks each provider that publishes limits about a model, on that model's first call and from
     * the health endpoint; a provider that publishes none has its profile trusted as written. A
     * {@link ModelLimitsSource} bean answers for its provider instead.
     */
    @Bean
    ModelLimitsVerifier modelLimitsVerifier(GuardedChatClientFactory factory, Providers providers,
            ObjectProvider<ModelLimitsSource> declared, Clock clock, ObjectProvider<ModelLimitsListener> listener,
            FailureClassifier classifier, ModelsProperties properties) {
        return new ModelLimitsVerifier(factory, providers, declared.orderedStream().toList(),
                properties.verifyLimits(), clock, properties.verifyLimitsRecheck(),
                listener.getIfAvailable(ModelLimitsListener::none), classifier);
    }

    @Bean
    ModelLimitsHealthIndicator modelLimitsHealthIndicator(ModelLimitsVerifier verifier) {
        return new ModelLimitsHealthIndicator(verifier);
    }

    /** Cooldowns and provider headroom, learned from calls; per process, like the in-memory stores. */
    @Bean
    ModelHealth modelHealth(Clock clock) {
        return new ModelHealth(clock);
    }

    /**
     * Each model's spend, and each agent's on it, for {@code factory.models.token-budgets},
     * {@code cost-budgets} and {@code agent-cost-budgets}. {@code factory.spend.backend: memory}
     * keeps it in this process; any other backend's module supplies the {@link SpendStore} every
     * instance shares.
     */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.SPEND, value = "memory")
    TokenLedger tokenLedger() {
        return new InMemoryTokenLedger();
    }

    /** The same ledger kept in the module's {@link SpendStore}, which every instance shares. */
    @Bean
    @ConditionalOnBackend(component = BackendComponent.SPEND, value = "!memory")
    TokenLedger sharedTokenLedger(SpendStore store) {
        return new StoreTokenLedger(store);
    }

    /**
     * Orders each agent's models by its category's strategy, and sends a call to the next one when a
     * model is down, rate-limited, disabled or out of budget.
     */
    @Bean
    ModelRouter modelRouter(ModelHealth health, TokenLedger ledger, ModelsProperties properties,
            ModelLimitsVerifier verifier, FailureClassifier classifier, Clock clock) {
        return new ModelRouter(health, ledger,
                new ModelRouter.Budgets(properties.tokenBudgets(), properties.costBudgets(),
                        properties.agentCostBudgets()),
                properties.routing(), properties.strategies(), verifier, classifier, clock);
    }

    /**
     * The one tokenizer: each model's calibrated estimator builds on it, and the board's compaction
     * counts with it.
     */
    @Bean
    TokenEstimator tokenEstimator() {
        return new JTokkitTokenEstimator();
    }

    /**
     * One calibrated estimator per model, shared by every agent on that model so that each call's
     * reported usage improves the estimates of all of them.
     */
    @Bean
    TokenEstimators tokenEstimators(TokenEstimator tokenEstimator) {
        return new TokenEstimators(tokenEstimator);
    }

    @Bean
    ContextSettings contextSettings(ContextProperties properties) {
        return properties.toSettings();
    }
}
