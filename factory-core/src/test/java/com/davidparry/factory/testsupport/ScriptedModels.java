package com.davidparry.factory.testsupport;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import com.embabel.agent.spi.LlmService;
import com.embabel.agent.spi.support.springai.SpringAiLlmService;
import com.embabel.common.ai.model.LlmOptions;
import com.embabel.common.ai.model.OptionsConverter;
import com.embabel.common.ai.model.PricingModel;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelSettings;
import com.davidparry.factory.adapter.llm.ProviderModels;

/**
 * Puts a {@link ScriptedChatModel} behind every provider, so a Spring test runs the real factory
 * pass on Embabel and reads the prompts it sends. Every model of one provider answers from that
 * provider's script, the beans {@code anthropicScript}, {@code openAiScript}, {@code ollamaScript}
 * and {@code modelJarsScript}. Each provider's own startup checks and options still apply; only the
 * calls are scripted.
 */
@TestConfiguration(proxyBeanMethods = false)
public class ScriptedModels {

    @Bean
    static Scripts scripts() {
        return new Scripts();
    }

    @Bean
    ScriptedChatModel anthropicScript(Scripts scripts) {
        return scripts.of(ModelProvider.ANTHROPIC);
    }

    @Bean
    ScriptedChatModel openAiScript(Scripts scripts) {
        return scripts.of(ModelProvider.OPENAI);
    }

    @Bean
    ScriptedChatModel ollamaScript(Scripts scripts) {
        return scripts.of(ModelProvider.OLLAMA);
    }

    @Bean
    ScriptedChatModel modelJarsScript(Scripts scripts) {
        return scripts.of(ModelProvider.MODELJARS);
    }

    /** One script per provider, and the post-processor that puts each behind its provider's models. */
    public static final class Scripts implements BeanPostProcessor {

        private final Map<ModelProvider, ScriptedChatModel> scripts = new EnumMap<>(ModelProvider.class);

        Scripts() {
            for (ModelProvider provider : ModelProvider.values()) {
                this.scripts.put(provider, ScriptedChatModel.scripted());
            }
        }

        public ScriptedChatModel of(ModelProvider provider) {
            return this.scripts.get(provider);
        }

        /** Forgets every script and every recorded prompt. */
        public void reset() {
            this.scripts.values().forEach(ScriptedChatModel::reset);
        }

        @Override
        public Object postProcessAfterInitialization(Object bean, String beanName) {
            if (bean instanceof ProviderModels real && !(bean instanceof Scripted)) {
                return new Scripted(real, of(real.provider()));
            }
            return bean;
        }
    }

    /** A provider's models, calling its script instead of the provider. */
    record Scripted(ProviderModels real, ScriptedChatModel script) implements ProviderModels {

        Scripted {
            Objects.requireNonNull(real, "real");
            Objects.requireNonNull(script, "script");
        }

        @Override
        public ModelProvider provider() {
            return this.real.provider();
        }

        /** Calls the script with the options the real provider's converter makes, such as its cache and keep-alive. */
        @Override
        public LlmService<?> build(ModelSettings settings, PricingModel pricing) {
            OptionsConverter converter = this.real.build(settings, pricing) instanceof SpringAiLlmService service
                    ? service.getOptionsConverter() : new Converter();
            return new SpringAiLlmService(settings.model(), provider().name().toLowerCase(Locale.ROOT), this.script,
                    converter, null, List.of(), pricing);
        }

        @Override
        public void check(ModelSettings settings, String where) {
            this.real.check(settings, where);
        }

        @Override
        public LlmOptions tune(LlmOptions options, ModelSettings settings) {
            return this.real.tune(options, settings);
        }
    }

    /** The sampling options a scripted model records, for a provider whose service lends no converter. */
    record Converter() implements OptionsConverter {

        @Override
        public ChatOptions convertOptions(LlmOptions options, String model) {
            return ToolCallingChatOptions.builder()
                    .model(model)
                    .temperature(options.getTemperature())
                    .topP(options.getTopP())
                    .topK(options.getTopK())
                    .maxTokens(options.getMaxTokens())
                    .build();
        }
    }
}
