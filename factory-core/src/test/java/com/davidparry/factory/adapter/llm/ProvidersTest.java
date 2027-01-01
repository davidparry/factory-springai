package com.davidparry.factory.adapter.llm;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.anthropic.client.AnthropicClient;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.ollama.api.OllamaChatOptions;

import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.model.ModelProfile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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
        assertThat(new OpenAiSupport(org.mockito.Mockito.mock(org.springframework.ai.openai.OpenAiChatModel.class))
                .chatModel()).isPresent();
        assertThat(new OllamaSupport(org.mockito.Mockito.mock(org.springframework.ai.ollama.OllamaChatModel.class), null)
                .chatModel()).isPresent();
        assertThat(new OllamaLimitsSource(org.mockito.Mockito.mock(org.springframework.ai.ollama.api.OllamaApi.class))
                .provider()).isEqualTo(com.davidparry.factory.adapter.llm.ModelProvider.OLLAMA);
    }

    @Test
    void ollamaThinkFollowsTheResolvedModel() {
        ModelProfile profile = ModelProfile.builder("tiny:1b").contextWindow(8192).maxOutputTokens(1024).build();
        ResolvedModel thinking = new ResolvedModel(ModelRole.DESIGN, ModelProvider.OLLAMA, "tiny:1b", profile, 512, null,
                null, null, null, null, true, null, null);
        ResolvedModel quiet = new ResolvedModel(ModelRole.DESIGN, ModelProvider.OLLAMA, "tiny:1b", profile, 512, null,
                null, null, null, null, false, null, null);

        assertThat(((OllamaChatOptions) new OllamaSupport(null, null).options(thinking).build()).getThinkOption())
                .isNotNull();
        assertThat(((OllamaChatOptions) new OllamaSupport(null, null).options(quiet).build()).getThinkOption())
                .isNotNull();
    }

    @Test
    void anOllamaModelProfiledWithoutNumCtxLeavesTheWindowToOllama() {
        ModelProfile profile = ModelProfile.builder("tiny:1b").contextWindow(8192).maxOutputTokens(1024).build();
        ResolvedModel tiny = new ResolvedModel(ModelRole.DESIGN, ModelProvider.OLLAMA, "tiny:1b", profile, 512, null,
                null);

        OllamaChatOptions options = (OllamaChatOptions) new OllamaSupport(null, null).options(tiny).build();

        assertThat(options.getNumCtx()).isNull();
        assertThat(options.getModel()).isEqualTo("tiny:1b");
    }

    @Test
    void anAnthropicRoleWithEffortNeedsAModelThatListsIt() {
        ModelProfile profile = ModelProfile.builder("claude").contextWindow(200_000).maxOutputTokens(64_000).build();
        ResolvedModel effortful = new ResolvedModel(ModelRole.DESIGN, ModelProvider.ANTHROPIC, "claude", profile, 1000,
                null, "high");
        AnthropicSupport anthropic = new AnthropicSupport(null);

        assertThat(anthropic.missingCapabilities(effortful, Set.of("effort"))).isEmpty();
        assertThat(anthropic.missingCapabilities(effortful, Set.of()))
                .containsExactly("lists no effort capability, but the role sets one");
        ResolvedModel plain = new ResolvedModel(ModelRole.DESIGN, ModelProvider.ANTHROPIC, "claude", profile, 1000,
                null, null);
        assertThat(anthropic.missingCapabilities(plain, Set.of())).as("no effort asked for").isEmpty();
    }

    @Test
    void anthropicPublishesItsLimitsOnlyWithAChatModelToAsk() {
        AnthropicChatModel chat = mock(AnthropicChatModel.class);
        when(chat.getAnthropicClient()).thenReturn(mock(AnthropicClient.class));

        assertThat(new AnthropicSupport(chat).limitsSource()).get().extracting(ModelLimitsSource::provider)
                .isEqualTo(ModelProvider.ANTHROPIC);
        assertThat(new AnthropicSupport(null).limitsSource()).isEmpty();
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
    }
}
