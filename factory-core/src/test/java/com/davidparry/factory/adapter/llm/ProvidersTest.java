package com.davidparry.factory.adapter.llm;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class ProvidersTest {

    @Test
    void eachProviderIsAnsweredByItsOwnSupportInProviderOrder() {
        Providers providers = new Providers(List.of(new OllamaSupport(null, null), new AnthropicSupport(null),
                new OpenAiSupport(null)));

        assertThat(providers.require(ModelProvider.OLLAMA)).isInstanceOf(OllamaSupport.class);
        assertThat(providers.all()).extracting(ProviderSupport::provider)
                .containsExactly(ModelProvider.OPENAI, ModelProvider.ANTHROPIC, ModelProvider.OLLAMA);
    }

    @Test
    void twoSupportsForOneProviderFailNamingBoth() {
        assertThatIllegalStateException()
                .isThrownBy(() -> new Providers(List.of(new AnthropicSupport(null), new AnthropicSupport(null))))
                .withMessage("Provider ANTHROPIC has two supports, AnthropicSupport and AnthropicSupport; keep one");
    }

    @Test
    void aSupportTakingAKeyNoLayerSetsFails() {
        ProviderSupport misspelt = new MisspeltSupport(Set.of("seed", "top_k"));

        assertThatIllegalStateException().isThrownBy(() -> new Providers(List.of(misspelt)))
                .withMessage("MisspeltSupport takes [top_k], which no layer sets; keys are "
                        + "[effort, num-ctx, prompt-cache, prompt-cache-ttl, seed, think, top-k]");
    }

    @Test
    void aProviderWithoutASupportFailsNamingTheSupportedOnes() {
        Providers providers = new Providers(List.of(new OllamaSupport(null, null)));

        assertThatIllegalStateException().isThrownBy(() -> providers.require(ModelProvider.OPENAI))
                .withMessage("Provider OPENAI has no ProviderSupport bean; supported providers are [OLLAMA]");
    }

    @Test
    void aProviderWhoseModuleIsNotPackagedNamesTheFlagThatPackagesIt() {
        Providers providers = new Providers(List.of(new OllamaSupport(null, null)));

        assertThatIllegalStateException().isThrownBy(() -> providers.require(ModelProvider.MODELJARS))
                .withMessage("Provider MODELJARS has no ProviderSupport bean; supported providers are [OLLAMA]. "
                        + "Build factory-app with -Dwith-modeljars");
        assertThat(ModelProvider.MODELJARS.module()).contains("modeljars");
        assertThat(ModelProvider.OPENAI.module()).as("core brings the vendors' supports").isEmpty();
    }

    @Test
    void aSupportWithoutAChatModelStillReadsErrorsButOffersNoModelOrLimits() {
        ProviderSupport anthropic = new AnthropicSupport(null);
        ProviderSupport ollama = new OllamaSupport(null, null);

        assertThat(anthropic.chatModel()).isEmpty();
        assertThat(anthropic.limitsSource()).isEmpty();
        assertThat(ollama.limitsSource()).isEmpty();
        assertThat(new OpenAiSupport(null).limitsSource()).as("OpenAI publishes no limits").isEmpty();
        assertThat(ollama.cutsLongPrompts()).isTrue();
        assertThat(anthropic.cutsLongPrompts()).isFalse();
        assertThat(anthropic.cachesByItself()).as("Anthropic caches only the prompts it is told to").isFalse();
        assertThat(new OpenAiSupport(null).missingCapabilities(null, Set.of())).isEmpty();
    }

    private record MisspeltSupport(Set<String> keys) implements ProviderSupport {

        @Override
        public ModelProvider provider() {
            return ModelProvider.OPENAI;
        }

        @Override
        public Optional<ChatModel> chatModel() {
            return Optional.empty();
        }

        @Override
        public ChatOptions.Builder<?> options(ResolvedModel model) {
            return ChatOptions.builder();
        }

        @Override
        public FinishReasons finishReasons() {
            return FinishReasons.normal("stop");
        }
    }
}
