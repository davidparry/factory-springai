package com.davidparry.factory.adapter.llm;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.anthropic.models.messages.OutputConfig;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicCacheOptions;
import org.springframework.ai.anthropic.AnthropicCacheStrategy;
import org.springframework.ai.anthropic.AnthropicCacheTtl;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.ollama.api.ThinkOption;
import org.springframework.ai.openai.responses.OpenAiResponsesChatOptions;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.LlmOptions;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.PromptCache;
import com.davidparry.factory.testsupport.Models;
import com.davidparry.factory.testsupport.ScriptedChatModel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GuardedChatClientFactoryTest {

    private static final ModelSettings CLAUDE =
            Models.anthropic("claude-sonnet-5-5").temperature(0.2).maxTokens(16000).effort("medium").settings();

    private static final ModelSettings QWEN_JUDGE =
            Models.ollama("qwen3:4b-thinking-2507-q4_K_M").maxTokens(1024).settings();

    private static final ModelSettings CODER =
            Models.ollama("qwen3.6:35b-a3b-coding-mtp-q4_K_M").maxTokens(4096).settings();

    private static final String PINNED = "sha256:" + "c".repeat(64);

    @Test
    void claudeGetsEffortAndNoSamplingParameters() {
        ResolvedModel design = factory(CLAUDE, QWEN_JUDGE).resolve(ModelRole.DESIGN);

        assertThat(design.temperature()).as("configured, but Sonnet 5.5 rejects it").isNull();
        assertThat(design.effort()).isEqualTo("medium");
        assertThat(design.maxTokens()).isEqualTo(16000);
        assertThat(design.numCtx()).as("num-ctx is Ollama's").isNull();

        AnthropicChatOptions options = (AnthropicChatOptions) options(design).build();
        assertThat(options.getTemperature()).isNull();
        assertThat(options.getTopP()).isNull();
        assertThat(options.getTopK()).isNull();
        assertThat(options.getMaxTokens()).isEqualTo(16000);
        assertThat(options.getOutputConfig()).isNotNull();
        assertThat(options.getOutputConfig().effort()).contains(OutputConfig.Effort.MEDIUM);
    }

    @Test
    void theLocalJudgeIsDeterministicAndPinsItsWindow() {
        ResolvedModel judge = factory(CLAUDE, QWEN_JUDGE).resolve(ModelRole.DECISION);

        assertThat(judge.temperature()).isZero();
        assertThat(judge.numCtx()).isEqualTo(32768);

        OllamaChatOptions options = (OllamaChatOptions) options(judge).build();
        assertThat(options.getNumCtx()).isEqualTo(32768);
        assertThat(options.getTemperature()).isZero();
        assertThat(options.getMaxTokens()).as("num_predict").isEqualTo(1024);
        assertThat(options.getThinkOption()).as("left to spring.ai.ollama.chat.think").isNull();
    }

    @Test
    void aRoleCanPinASmallerWindowThanTheProfile() {
        ModelSettings smaller = Models.ollama("qwen3:4b-thinking-2507-q4_K_M").maxTokens(1024).numCtx(8192).settings();

        ResolvedModel judge = factory(CLAUDE, smaller).resolve(ModelRole.DECISION);

        assertThat(judge.numCtx()).isEqualTo(8192);
        assertThat(judge.profile().usable()).isEqualTo(4096);
    }

    @Test
    void refusesAJudgeOnAModelThatRejectsSampling() {
        ModelSettings claudeJudge = Models.anthropic("claude-sonnet-5-5").maxTokens(1024).settings();

        assertThatIllegalStateException().isThrownBy(() -> factory(CLAUDE, claudeJudge).resolve(ModelRole.DECISION))
                .withMessageContaining("factory.models.decision")
                .withMessageContaining("rejects sampling");
    }

    @Test
    void refusesAJudgeTemperatureEvenInTheCategoryDefault() {
        ModelSettings warmJudge =
                Models.ollama("qwen3:4b-thinking-2507-q4_K_M").maxTokens(1024).temperature(0.7).settings();

        assertThatIllegalStateException().isThrownBy(() -> factory(CLAUDE, warmJudge).resolve(ModelRole.DECISION))
                .withMessageContaining("factory.models.decision.temperature is set")
                .withMessageContaining("temperature 0");
    }

    @Test
    void refusesMoreOutputThanTheModelCanProduce() {
        ModelSettings greedy = Models.ollama("qwen3:4b-thinking-2507-q4_K_M").maxTokens(40000).settings();

        assertThatIllegalStateException().isThrownBy(() -> factory(CLAUDE, greedy).resolve(ModelRole.DECISION))
                .withMessageContaining("factory.models.decision.max-tokens is 40000")
                .withMessageContaining("32768");
        ModelSettings mute = Models.ollama("qwen3:4b-thinking-2507-q4_K_M").maxTokens(0).settings();
        assertThatIllegalStateException().isThrownBy(() -> factory(CLAUDE, mute).resolve(ModelRole.DECISION))
                .withMessageContaining("factory.models.decision.max-tokens is 0");
    }

    @Test
    void aModelTheCatalogDoesNotAllowIsRefusedNamingTheKey() {
        assertThatIllegalStateException()
                .isThrownBy(() -> StubCatalog.of(CLAUDE, QWEN_JUDGE).allowOnly("qwen3:4b-thinking-2507-q4_K_M")
                        .factory(twoProviders()).resolve(ModelRole.DESIGN))
                .withMessageStartingWith("factory.models.design.model: Model 'claude-sonnet-5-5' is not allowed");
    }

    @Test
    void aSampledCloudModelDropsWhatItsProviderTakesNoneOfAndADeprecatedOneStillRuns() {
        ModelProfiles cloud = new ModelProfiles(Map.of(
                "claude-haiku-4-5", ModelProfile.builder("claude-haiku-4-5").contextWindow(200_000)
                        .maxOutputTokens(64_000).deprecated(true).build(),
                "gpt-4.1", ModelProfile.builder("gpt-4.1").contextWindow(1_047_576).maxOutputTokens(32_768).build()));
        Map<ModelProvider, ChatModel> models = twoProviders();
        models.put(ModelProvider.OPENAI, ScriptedChatModel.scripted());

        ResolvedModel haiku = StubCatalog.of(Models.anthropic("claude-haiku-4-5").maxTokens(4096).seed(5).settings(),
                QWEN_JUDGE).factory(models, cloud).resolve(ModelRole.DESIGN);
        ResolvedModel gpt = StubCatalog.of(Models.openAi("gpt-4.1").maxTokens(4096).topK(40).seed(3).settings(),
                QWEN_JUDGE).factory(models, cloud).resolve(ModelRole.DESIGN);

        assertThat(haiku.seed()).as("Anthropic takes no seed").isNull();
        assertThat(haiku.profile().deprecated()).isTrue();
        assertThat(gpt.topK()).as("OpenAI takes no top-k").isNull();
        assertThat(gpt.seed()).as("the Responses API takes no seed").isNull();
    }

    @Test
    void aKeyNoProviderTakesSaysSoAndOneTwoProvidersTakeNamesBoth() {
        ModelSettings claudeWindow = Models.anthropic("claude-sonnet-5-5").maxTokens(16000).numCtx(8192).settings();
        Providers anthropicOnly = new Providers(List.of(new AnthropicSupport(null)));
        Providers twoWindows = new Providers(List.of(new AnthropicSupport(null), new OllamaSupport(null, null),
                new PlainSupport(ModelProvider.MODELJARS, Set.of("num-ctx"))));

        assertThatIllegalStateException()
                .isThrownBy(() -> StubCatalog.of(claudeWindow, QWEN_JUDGE)
                        .factory(twoProviders(), StubCatalog.PROFILES, anthropicOnly).resolve(ModelRole.DESIGN))
                .withMessageContaining("factory.models.design.num-ctx applies only to no provider, not anthropic");
        assertThatIllegalStateException()
                .isThrownBy(() -> StubCatalog.of(claudeWindow, QWEN_JUDGE)
                        .factory(twoProviders(), StubCatalog.PROFILES, twoWindows).resolve(ModelRole.DESIGN))
                .withMessageContaining("applies only to the ollama and modeljars providers, not anthropic");
    }

    @Test
    void aProviderWithoutAPromptCacheIsNotAskedToCache() {
        ModelProfiles local = new ModelProfiles(
                Map.of("tiny", ModelProfile.builder("tiny").contextWindow(8192).maxOutputTokens(1024).build()));
        Map<ModelProvider, ChatModel> models = twoProviders();
        models.put(ModelProvider.MODELJARS, ScriptedChatModel.scripted());
        Providers providers = new Providers(List.of(new AnthropicSupport(null), new OllamaSupport(null, null),
                new PlainSupport(ModelProvider.MODELJARS, Set.of())));
        ModelSettings cached = Models.keys().provider(ModelProvider.MODELJARS).model("tiny").maxTokens(512)
                .promptCache(PromptCache.CONVERSATION).settings();

        ResolvedModel tiny = StubCatalog.of(cached, QWEN_JUDGE).factory(models, local, providers)
                .resolve(ModelRole.DESIGN);

        assertThat(tiny.promptCache()).isEqualTo(PromptCache.OFF);
    }

    @Test
    void defaultsMaxTokensWithinTheModelsLimit() {
        ModelSettings unset = Models.ollama("qwen3:4b-thinking-2507-q4_K_M").settings();

        assertThat(factory(CLAUDE, unset).resolve(ModelRole.DECISION).maxTokens())
                .isEqualTo(GuardedChatClientFactory.DEFAULT_MAX_TOKENS);
    }

    @Test
    void refusesAPinnedWindowOutsideOllamaOrBeyondTheModel() {
        ModelSettings claudeWindow =
                Models.anthropic("claude-sonnet-5-5").maxTokens(16000).numCtx(8192).settings();
        ModelSettings tooWide =
                Models.ollama("qwen3:4b-thinking-2507-q4_K_M").maxTokens(1024).numCtx(300_000).settings();

        assertThatIllegalStateException().isThrownBy(() -> factory(claudeWindow, QWEN_JUDGE).resolve(ModelRole.DESIGN))
                .withMessageContaining("factory.models.design.num-ctx applies only to the ollama provider");
        assertThatIllegalStateException().isThrownBy(() -> factory(CLAUDE, tooWide).resolve(ModelRole.DECISION))
                .withMessageContaining("factory.models.decision.num-ctx is 300000");
    }

    @Test
    void effortIsDroppedOutsideAnthropicAndValidatedInside() {
        ModelSettings ollamaEffort =
                Models.ollama("qwen3:4b-thinking-2507-q4_K_M").maxTokens(1024).effort("high").settings();
        ModelSettings wrongEffort =
                Models.anthropic("claude-sonnet-5-5").maxTokens(16000).effort("extreme").settings();

        assertThat(factory(CLAUDE, ollamaEffort).resolve(ModelRole.DECISION).effort()).isNull();
        assertThatIllegalStateException().isThrownBy(() -> factory(wrongEffort, QWEN_JUDGE).resolve(ModelRole.DESIGN))
                .withMessageContaining("extreme");
    }

    @Test
    void claudeCachesOnlyWhenAskedAndForAsLongAsAsked() {
        ModelSettings conversation = Models.anthropic("claude-sonnet-5-5").maxTokens(16000)
                .promptCache(PromptCache.CONVERSATION).settings();
        ModelSettings systemForAnHour = Models.anthropic("claude-sonnet-5-5").maxTokens(16000)
                .promptCache(PromptCache.SYSTEM).promptCacheTtl("1H").settings();

        ResolvedModel uncached = factory(CLAUDE, QWEN_JUDGE).resolve(ModelRole.DESIGN);
        ResolvedModel cached = factory(conversation, QWEN_JUDGE).resolve(ModelRole.DESIGN);
        ResolvedModel hourly = factory(systemForAnHour, QWEN_JUDGE).resolve(ModelRole.DESIGN);

        assertThat(uncached.promptCache()).as("off unless asked").isEqualTo(PromptCache.OFF);
        assertThat(cacheOptions(uncached).getStrategy()).isEqualTo(AnthropicCacheStrategy.NONE);

        assertThat(cached.promptCache()).isEqualTo(PromptCache.CONVERSATION);
        assertThat(cached.promptCacheTtl()).isNull();
        AnthropicCacheOptions conversationOptions = cacheOptions(cached);
        assertThat(conversationOptions.getStrategy()).isEqualTo(AnthropicCacheStrategy.CONVERSATION_HISTORY);
        assertThat(conversationOptions.isCacheToolResults()).as("each tool round reads the rounds before it")
                .isTrue();
        assertThat(conversationOptions.getMessageTypeTtl().values()).containsOnly(AnthropicCacheTtl.FIVE_MINUTES);

        assertThat(hourly.promptCacheTtl()).isEqualTo("1h");
        AnthropicCacheOptions systemOptions = cacheOptions(hourly);
        assertThat(systemOptions.getStrategy()).isEqualTo(AnthropicCacheStrategy.SYSTEM_AND_TOOLS);
        assertThat(systemOptions.getMessageTypeTtl().values()).as("one lifetime for every breakpoint")
                .containsOnly(AnthropicCacheTtl.ONE_HOUR);
    }

    @Test
    void providersThatCacheEveryPromptByThemselvesAreNotAskedTo() {
        ModelSettings uncachedJudge = Models.ollama("qwen3:4b-thinking-2507-q4_K_M").maxTokens(1024)
                .promptCache(PromptCache.OFF).promptCacheTtl("1h").settings();
        ModelSettings gpt = Models.openAi("gpt-6.1-sol").maxTokens(8000).settings();
        Map<ModelProvider, ChatModel> models = new EnumMap<>(ModelProvider.class);
        models.put(ModelProvider.OPENAI, ScriptedChatModel.scripted());
        models.put(ModelProvider.OLLAMA, ScriptedChatModel.scripted());

        ResolvedModel judge = factory(CLAUDE, uncachedJudge).resolve(ModelRole.DECISION);
        ResolvedModel design = StubCatalog.of(gpt, QWEN_JUDGE).factory(models).resolve(ModelRole.DESIGN);

        assertThat(judge.promptCache()).as("Ollama caches whatever it was asked").isEqualTo(PromptCache.CONVERSATION);
        assertThat(judge.promptCacheTtl()).isNull();
        assertThat(design.promptCache()).isEqualTo(PromptCache.CONVERSATION);
    }

    @Test
    void aCacheLifetimeIsOneAnthropicKeepsAndIsDroppedWithTheCacheOff() {
        ModelSettings tenMinutes = Models.anthropic("claude-sonnet-5-5").maxTokens(16000)
                .promptCache(PromptCache.SYSTEM).promptCacheTtl("10m").settings();
        ModelSettings lifetimeOnly = Models.anthropic("claude-sonnet-5-5").maxTokens(16000).promptCacheTtl("1h")
                .settings();

        assertThatIllegalStateException().isThrownBy(() -> factory(tenMinutes, QWEN_JUDGE).resolve(ModelRole.DESIGN))
                .withMessageContaining("factory.models.design.prompt-cache-ttl must be 5m or 1h, not '10m'");
        assertThat(factory(lifetimeOnly, QWEN_JUDGE).resolve(ModelRole.DESIGN).promptCacheTtl()).isNull();
    }

    @Test
    void aPricedModelAskedToCacheNeedsTheCachesOwnPrices() {
        ModelProfile seed = StubCatalog.PROFILES.require("claude-sonnet-5-5");
        ModelProfile listOnly = claude(seed).build();
        ModelProfile shortWritesOnly = claude(seed).cachePrices(0.10, 2.50, null).build();
        ModelSettings conversation = Models.anthropic("claude-sonnet-5-5").maxTokens(16000)
                .promptCache(PromptCache.CONVERSATION).settings();
        ModelSettings hourly = Models.anthropic("claude-sonnet-5-5").maxTokens(16000)
                .promptCache(PromptCache.CONVERSATION).promptCacheTtl("1h").settings();

        assertThatIllegalStateException()
                .isThrownBy(() -> StubCatalog.of(conversation, QWEN_JUDGE)
                        .factory(twoProviders(), new ModelProfiles(Map.of("claude-sonnet-5-5", listOnly)))
                        .resolve(ModelRole.DESIGN))
                .withMessageContaining("factory.models.design.prompt-cache is conversation")
                .withMessageContaining("cache-read-usd-per-mtok and cache-write-usd-per-mtok");
        assertThatIllegalStateException()
                .isThrownBy(() -> StubCatalog.of(hourly, QWEN_JUDGE)
                        .factory(twoProviders(), new ModelProfiles(Map.of("claude-sonnet-5-5", shortWritesOnly)))
                        .resolve(ModelRole.DESIGN))
                .withMessageContaining("cache-write-long-usd-per-mtok");
        assertThat(factory(hourly, QWEN_JUDGE).resolve(ModelRole.DESIGN).caches()).as("the seeds price the cache")
                .isTrue();
        ModelProfile unpriced = claude(seed).prices(null, null).build();
        assertThat(StubCatalog.of(conversation, QWEN_JUDGE)
                .factory(twoProviders(), new ModelProfiles(Map.of("claude-sonnet-5-5", unpriced)))
                .resolve(ModelRole.DESIGN).caches()).as("an unpriced model costs nothing either way").isTrue();
    }

    @Test
    void aModelWithoutAProfileFailsWithWhereToAddOne() {
        ModelSettings unknown = Models.ollama("mystery:7b").maxTokens(1024).settings();

        assertThatIllegalStateException().isThrownBy(() -> factory(CLAUDE, unknown).resolve(ModelRole.DECISION))
                .withMessageContaining("factory.models.decision.model")
                .withMessageContaining("mystery:7b")
                .withMessageContaining("models/profiles.yml");
    }

    @Test
    void anOllamaNameItsRegistryCanMoveIsRefusedNamingTheKey() {
        for (String moving : List.of("qwen3", "qwen3:latest", "registry.local:5000/qwen3")) {
            ModelProfiles profiles = new ModelProfiles(Map.of(moving, local(moving).digest(PINNED).build()));
            ModelSettings judge = Models.ollama(moving).maxTokens(1024).settings();

            assertThatIllegalStateException()
                    .isThrownBy(() -> StubCatalog.of(CLAUDE, judge).factory(twoProviders(), profiles)
                            .resolve(ModelRole.DECISION))
                    .as(moving)
                    .withMessageContaining("factory.models.decision.model is '%s'".formatted(moving))
                    .withMessageContaining("latest moves")
                    .withMessageContaining("most specific tag");
        }
    }

    @Test
    void anOllamaModelWhoseProfilePinsNoBuildIsRefused() {
        String judge = "qwen3:4b-thinking-2507-q4_K_M";
        ModelProfiles unpinned = new ModelProfiles(Map.of(judge, local(judge).build()));

        assertThatIllegalStateException()
                .isThrownBy(() -> StubCatalog.of(CLAUDE, QWEN_JUDGE).factory(twoProviders(), unpinned)
                        .resolve(ModelRole.DECISION))
                .withMessageContaining("factory.models.decision.model is '%s'".formatted(judge))
                .withMessageContaining("pins no build")
                .withMessageContaining("factory.models.profiles.[%s]".formatted(judge));
        assertThat(factory(CLAUDE, QWEN_JUDGE).resolve(ModelRole.DECISION).profile().digest())
                .as("the seeds pin it").startsWith("sha256:359d7dd4bcda");
    }

    @Test
    void refusesProviderDefaultsThatWouldSendSamplingToAModelThatRejectsIt() {
        ChatModel anthropic = mock(ChatModel.class);
        when(anthropic.getOptions()).thenReturn(ChatOptions.builder().temperature(0.7).build());
        Map<ModelProvider, ChatModel> models = new EnumMap<>(ModelProvider.class);
        models.put(ModelProvider.ANTHROPIC, anthropic);
        models.put(ModelProvider.OLLAMA, ScriptedChatModel.scripted());

        assertThatIllegalStateException()
                .isThrownBy(() -> StubCatalog.of(CLAUDE, QWEN_JUDGE).factory(models).resolve(ModelRole.DESIGN))
                .withMessageContaining("spring.ai.anthropic.chat.options");
    }

    @Test
    void everySamplingDefaultIsCheckedAndAProviderMayHaveNoDefaults() {
        for (ChatOptions defaults : List.of(ChatOptions.builder().topP(0.9).build(),
                ChatOptions.builder().topK(20).build())) {
            ChatModel anthropic = mock(ChatModel.class);
            when(anthropic.getOptions()).thenReturn(defaults);
            Map<ModelProvider, ChatModel> models = twoProviders();
            models.put(ModelProvider.ANTHROPIC, anthropic);

            assertThatIllegalStateException()
                    .isThrownBy(() -> StubCatalog.of(CLAUDE, QWEN_JUDGE).factory(models).resolve(ModelRole.DESIGN))
                    .withMessageContaining("spring.ai.anthropic.chat.options");
        }
        Map<ModelProvider, ChatModel> models = twoProviders();
        models.put(ModelProvider.ANTHROPIC, mock(ChatModel.class));

        assertThat(StubCatalog.of(CLAUDE, QWEN_JUDGE).factory(models).resolve(ModelRole.DESIGN).model())
                .isEqualTo("claude-sonnet-5-5");
    }

    @Test
    void openAiReasoningModelsGetMaxOutputTokensOnTheResponsesApi() {
        ModelSettings gpt = Models.openAi("gpt-6.1-sol").temperature(0.3).maxTokens(8000).settings();
        Map<ModelProvider, ChatModel> models = new EnumMap<>(ModelProvider.class);
        models.put(ModelProvider.OPENAI, ScriptedChatModel.scripted());
        models.put(ModelProvider.OLLAMA, ScriptedChatModel.scripted());

        ResolvedModel design = StubCatalog.of(gpt, QWEN_JUDGE).factory(models).resolve(ModelRole.DESIGN);
        OpenAiResponsesChatOptions options = (OpenAiResponsesChatOptions) options(design).build();

        assertThat(options.getMaxOutputTokens()).isEqualTo(8000);
        assertThat(options.getTemperature()).isNull();
    }

    @Test
    void ollamaGetsEverySamplingKeyItsSeedAndItsThinkSwitch() {
        ModelSettings coder = Models.ollama("qwen3.6:35b-a3b-coding-mtp-q4_K_M").temperature(0.3).topP(0.9).topK(40)
                .seed(7).think(false).maxTokens(4096).settings();

        ResolvedModel design = factory(coder, QWEN_JUDGE).resolve(ModelRole.DESIGN);
        OllamaChatOptions options = (OllamaChatOptions) options(design).build();

        assertThat(options.getTemperature()).isEqualTo(0.3);
        assertThat(options.getTopP()).isEqualTo(0.9);
        assertThat(options.getTopK()).isEqualTo(40);
        assertThat(options.getSeed()).isEqualTo(7);
        assertThat(options.getThinkOption()).isEqualTo(ThinkOption.ThinkBoolean.DISABLED);
    }

    @Test
    void keysAProviderDoesNotTakeAreDroppedAndTheRestMapped() {
        ModelProfile sampled = StubCatalog.PROFILES.require("qwen3.6:35b-a3b-coding-mtp-q4_K_M").withNumCtx(null);
        ResolvedModel openAi = new ResolvedModel(ModelRole.DESIGN, ModelProvider.OPENAI, "gpt-4.1", sampled, 2000, 0.4,
                0.8, null, 11, null, null, null, null);
        ResolvedModel anthropic = new ResolvedModel(ModelRole.DESIGN, ModelProvider.ANTHROPIC, "claude-haiku", sampled,
                2000, 0.4, 0.8, 20, null, null, null, null, null);

        OpenAiResponsesChatOptions openAiOptions = (OpenAiResponsesChatOptions) options(openAi).build();
        AnthropicChatOptions anthropicOptions = (AnthropicChatOptions) options(anthropic).build();

        assertThat(openAiOptions.getMaxOutputTokens()).isEqualTo(2000);
        assertThat(openAiOptions.getTopP()).isEqualTo(0.8);
        assertThat(openAiOptions.getTopK()).isNull();
        assertThat(anthropicOptions.getTopP()).isEqualTo(0.8);
        assertThat(anthropicOptions.getTopK()).isEqualTo(20);
        assertThat(anthropicOptions.getTemperature()).isEqualTo(0.4);

        ModelSettings openAiTopK = Models.openAi("gpt-6.1-sol").maxTokens(8000).seed(3).settings();
        Map<ModelProvider, ChatModel> models = new EnumMap<>(ModelProvider.class);
        models.put(ModelProvider.OPENAI, ScriptedChatModel.scripted());
        models.put(ModelProvider.OLLAMA, ScriptedChatModel.scripted());
        ResolvedModel reasoning = StubCatalog.of(openAiTopK, QWEN_JUDGE).factory(models).resolve(ModelRole.DESIGN);
        assertThat(reasoning.seed()).as("gpt-6.1-sol rejects sampling, and seed with it").isNull();
    }

    @Test
    void anthropicTakesNoSeedAndOnlyOllamaThinksOnRequest() {
        ModelSettings claude = Models.anthropic("claude-sonnet-5-5").maxTokens(16000).seed(5).think(true).settings();
        ModelSettings instruct = Models.ollama("qwen3:4b-instruct-2507-q4_K_M").maxTokens(1024).think(true).settings();

        ResolvedModel design = factory(claude, QWEN_JUDGE).resolve(ModelRole.DESIGN);
        ResolvedModel judge = factory(CLAUDE, instruct).resolve(ModelRole.DECISION);

        assertThat(design.seed()).isNull();
        assertThat(design.think()).isNull();
        assertThat(judge.think()).as("qwen3:4b-instruct-2507-q4_K_M does not think").isNull();
    }

    @Test
    void outOfRangeSamplingIsRefusedNamingTheKey() {
        ModelSettings hot = Models.ollama("qwen3.6:35b-a3b-coding-mtp-q4_K_M").temperature(3.0).settings();
        ModelSettings wideP = Models.ollama("qwen3.6:35b-a3b-coding-mtp-q4_K_M").topP(1.5).settings();
        ModelSettings noK = Models.ollama("qwen3.6:35b-a3b-coding-mtp-q4_K_M").topK(0).settings();

        assertThatIllegalStateException().isThrownBy(() -> factory(hot, QWEN_JUDGE).resolve(ModelRole.DESIGN))
                .withMessageContaining("factory.models.design.temperature is 3.0");
        assertThatIllegalStateException().isThrownBy(() -> factory(wideP, QWEN_JUDGE).resolve(ModelRole.DESIGN))
                .withMessageContaining("factory.models.design.top-p is 1.5");
        assertThatIllegalStateException().isThrownBy(() -> factory(noK, QWEN_JUDGE).resolve(ModelRole.DESIGN))
                .withMessageContaining("factory.models.design.top-k is 0");
        ModelSettings frozen = Models.ollama("qwen3.6:35b-a3b-coding-mtp-q4_K_M").temperature(-0.5).settings();
        ModelSettings noP = Models.ollama("qwen3.6:35b-a3b-coding-mtp-q4_K_M").topP(0.0).settings();
        assertThatIllegalStateException().isThrownBy(() -> factory(frozen, QWEN_JUDGE).resolve(ModelRole.DESIGN))
                .withMessageContaining("factory.models.design.temperature is -0.5");
        assertThatIllegalStateException().isThrownBy(() -> factory(noP, QWEN_JUDGE).resolve(ModelRole.DESIGN))
                .withMessageContaining("factory.models.design.top-p is 0.0");
    }

    @Test
    void theBuilderSendsTheResolvedOptionsToTheModel() {
        ScriptedChatModel ollama = ScriptedChatModel.scripted().respondsWith("ok");
        Map<ModelProvider, ChatModel> models = new EnumMap<>(ModelProvider.class);
        models.put(ModelProvider.ANTHROPIC, ScriptedChatModel.scripted());
        models.put(ModelProvider.OLLAMA, ollama);
        GuardedChatClientFactory factory = StubCatalog.of(CLAUDE, QWEN_JUDGE).factory(models);

        String reply = factory.builderFor(factory.resolve(ModelRole.DECISION)).build().prompt().user("hi").call()
                .content();

        assertThat(reply).isEqualTo("ok");
        assertThat(ollama.lastPrompt().getOptions().getModel()).isEqualTo("qwen3:4b-thinking-2507-q4_K_M");
        assertThat(ollama.lastPrompt().getOptions().getMaxTokens()).isEqualTo(1024);
    }

    @Test
    void eachRequestCarriesTheCacheOptionsAndTheProvidersOwnDefaults() {
        ScriptedChatModel claude = ScriptedChatModel.scripted().withOptions(AnthropicChatOptions.builder().build())
                .respondsWith("ok");
        ScriptedChatModel ollama = ScriptedChatModel.scripted()
                .withOptions(OllamaChatOptions.builder().keepAlive("30m").build())
                .respondsWith("ok");
        Map<ModelProvider, ChatModel> models = new EnumMap<>(ModelProvider.class);
        models.put(ModelProvider.ANTHROPIC, claude);
        models.put(ModelProvider.OLLAMA, ollama);
        ModelSettings conversation = Models.anthropic("claude-sonnet-5-5").maxTokens(16000).effort("medium")
                .promptCache(PromptCache.CONVERSATION).settings();
        GuardedChatClientFactory factory = StubCatalog.of(conversation, QWEN_JUDGE).factory(models);

        factory.builderFor(factory.resolve(ModelRole.DESIGN)).build().prompt().user("hi").call().content();
        factory.builderFor(factory.resolve(ModelRole.DECISION)).build().prompt().user("hi").call().content();

        AnthropicChatOptions designed = (AnthropicChatOptions) claude.lastPrompt().getOptions();
        assertThat(designed.getCacheOptions().getStrategy()).isEqualTo(AnthropicCacheStrategy.CONVERSATION_HISTORY);
        assertThat(designed.getCacheOptions().isCacheToolResults()).isTrue();
        assertThat(designed.getOutputConfig().effort()).as("set in the same builder as the cache, so both are sent")
                .contains(OutputConfig.Effort.MEDIUM);
        assertThat(designed.getMaxTokens()).isEqualTo(16000);
        OllamaChatOptions judged = (OllamaChatOptions) ollama.lastPrompt().getOptions();
        assertThat(judged.getKeepAlive()).as("the model's default keep-alive, under the judge's own options")
                .isEqualTo("30m");
        assertThat(judged.getModel()).isEqualTo("qwen3:4b-thinking-2507-q4_K_M");
    }

    @Test
    void resolvesEachRoleOnce() {
        GuardedChatClientFactory factory = factory(CLAUDE, QWEN_JUDGE);

        assertThat(factory.resolve(ModelRole.DESIGN)).isSameAs(factory.resolve(ModelRole.DESIGN));
    }

    @Test
    void anAgentWithoutSettingsOfItsOwnRunsOnTheCategoryThenItsFallbacks() {
        GuardedChatClientFactory factory = StubCatalog.of(CLAUDE, QWEN_JUDGE)
                .fallback(ModelRole.DESIGN, CODER)
                .fallback(ModelRole.DESIGN, Models.anthropic("claude-sonnet-5-5").maxTokens(8000).settings())
                .factory(twoProviders());

        List<ResolvedModel> chain = factory.candidates(AgentId.DESIGN_COMPONENTS, ModelRole.DESIGN, LlmOptions.none());

        assertThat(chain).extracting(ResolvedModel::model).containsExactly("claude-sonnet-5-5",
                "qwen3.6:35b-a3b-coding-mtp-q4_K_M");
        assertThat(chain.get(1).maxTokens()).as("the fallback's own model keys").isEqualTo(4096);
        assertThat(chain.get(1).effort()).as("Claude's effort never lands on Ollama").isNull();
        assertThat(chain.get(1).temperature()).as("the category's sampling default").isEqualTo(0.2);
        assertThat(factory.candidates(AgentId.DESIGN_COMPONENTS, ModelRole.DESIGN, LlmOptions.none()))
                .isSameAs(chain);
    }

    @Test
    void anAgentOnItsOwnModelFallsBackToTheCategoryDefaultBeforeTheFallbacks() {
        ModelSettings override =
                Models.ollama("qwen3:4b-thinking-2507-q4_K_M").temperature(0.3).maxTokens(2048).settings();
        GuardedChatClientFactory factory = StubCatalog.of(CLAUDE, QWEN_JUDGE)
                .fallback(ModelRole.DESIGN, CODER)
                .agent(AgentId.DESIGN_COMPONENTS, override)
                .factory(twoProviders());

        List<ResolvedModel> chain = factory.candidates(AgentId.DESIGN_COMPONENTS, ModelRole.DESIGN, LlmOptions.none());

        assertThat(chain).extracting(ResolvedModel::model).containsExactly("qwen3:4b-thinking-2507-q4_K_M",
                "claude-sonnet-5-5", "qwen3.6:35b-a3b-coding-mtp-q4_K_M");
        assertThat(chain.get(0).temperature()).isEqualTo(0.3);
        assertThat(chain.get(0).maxTokens()).isEqualTo(2048);
        assertThat(chain.get(1).effort()).as("the category default keeps its own model keys").isEqualTo("medium");
        assertThat(chain.get(1).maxTokens()).isEqualTo(16000);
        assertThat(chain.get(2).temperature()).as("the agent's sampling carries to the fallback").isEqualTo(0.3);
        assertThat(factory.resolvedModels()).extracting(ResolvedModel::model)
                .containsExactlyInAnyOrder("qwen3:4b-thinking-2507-q4_K_M", "claude-sonnet-5-5",
                        "qwen3.6:35b-a3b-coding-mtp-q4_K_M");
    }

    @Test
    void thePackSitsBetweenTheCategoryAndTheEnvironmentAndErrorsNameTheLayer() {
        ModelSettings ollamaDesign = Models.ollama("qwen3.6:35b-a3b-coding-mtp-q4_K_M").maxTokens(4096).settings();
        LlmOptions pack = new LlmOptions(null, null, 0.25, null, null, null, 12000, null, null, null, null, null);
        GuardedChatClientFactory factory = StubCatalog.of(ollamaDesign, QWEN_JUDGE)
                .agent(AgentId.DESIGN_COMPONENTS, Models.keys().temperature(0.4).settings())
                .factory(twoProviders());

        ResolvedModel model = factory.candidates(AgentId.DESIGN_COMPONENTS, ModelRole.DESIGN, pack).getFirst();

        assertThat(model.temperature()).as("the environment wins").isEqualTo(0.4);
        assertThat(model.maxTokens()).as("the pack's, on the same model").isEqualTo(12000);

        LlmOptions greedy = new LlmOptions(null, null, null, null, null, null, 40000, null, null, null, null, null);
        assertThatIllegalStateException()
                .isThrownBy(() -> factory.candidates(AgentId.READINESS, ModelRole.DESIGN, greedy))
                .withMessageContaining("llm.max-tokens in agent pack 'readiness' is 40000");
    }

    @Test
    void anOverrideForAnAgentNoPackDefinesFailsStartup() {
        GuardedChatClientFactory factory = StubCatalog.of(CLAUDE, QWEN_JUDGE)
                .agent(new AgentId("design.componets"), Models.keys().maxTokens(100).settings())
                .factory(twoProviders());

        assertThatIllegalStateException()
                .isThrownBy(() -> factory.requireKnownAgents(List.of(AgentId.DESIGN_COMPONENTS, AgentId.READINESS)))
                .withMessageContaining("design.componets")
                .withMessageContaining("design.components");
        GuardedChatClientFactory known = StubCatalog.of(CLAUDE, QWEN_JUDGE)
                .agent(AgentId.READINESS, Models.keys().maxTokens(100).settings())
                .factory(twoProviders());
        assertThatNoException()
                .isThrownBy(() -> known.requireKnownAgents(List.of(AgentId.DESIGN_COMPONENTS, AgentId.READINESS)));
    }

    private static Map<ModelProvider, ChatModel> twoProviders() {
        Map<ModelProvider, ChatModel> models = new EnumMap<>(ModelProvider.class);
        models.put(ModelProvider.ANTHROPIC, ScriptedChatModel.scripted());
        models.put(ModelProvider.OLLAMA, ScriptedChatModel.scripted());
        return models;
    }

    private static GuardedChatClientFactory factory(ModelSettings design, ModelSettings decision) {
        return StubCatalog.of(design, decision).factory(twoProviders());
    }

    /** The options a client built for {@code model} sends. */
    private static ChatOptions.Builder<?> options(ResolvedModel model) {
        return factory(CLAUDE, QWEN_JUDGE).options(model);
    }

    private static AnthropicCacheOptions cacheOptions(ResolvedModel model) {
        return ((AnthropicChatOptions) options(model).build()).getCacheOptions();
    }

    /** Claude as seeded, at its list prices and no others. */
    private static ModelProfile.Builder claude(ModelProfile seed) {
        return ModelProfile.builder(seed.model()).contextWindow(seed.contextWindow())
                .maxOutputTokens(seed.maxOutputTokens()).sampling(seed.sampling()).thinking(seed.thinking())
                .prices(seed.inputUsdPerMtok(), seed.outputUsdPerMtok());
    }

    private static ModelProfile.Builder local(String model) {
        return ModelProfile.builder(model).contextWindow(262144).maxOutputTokens(32768).numCtx(32768);
    }

    /** A provider that takes only {@code keys} and keeps no prompt cache. */
    private record PlainSupport(ModelProvider provider, Set<String> keys) implements ProviderSupport {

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
