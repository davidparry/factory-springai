package com.davidparry.factory.adapter.agent;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;

import com.davidparry.factory.adapter.llm.AgentCostBudget;
import com.davidparry.factory.adapter.llm.CalibratedTokenEstimator;
import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.InMemoryTokenLedger;
import com.davidparry.factory.adapter.llm.JTokkitTokenEstimator;
import com.davidparry.factory.adapter.llm.ModelGate;
import com.davidparry.factory.adapter.llm.ModelHealth;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ModelRouter;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.adapter.llm.RoutingSettings;
import com.davidparry.factory.adapter.llm.TokenEstimators;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.MemorySelector;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.ToolId;
import com.davidparry.factory.domain.model.ContextBudget;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.Thinking;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.LookupTool;
import com.davidparry.factory.testsupport.OfflineProviders;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.TestAgents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ChatClientAgentFactoryTest {

    private final CalibratedTokenEstimator estimator = new CalibratedTokenEstimator(new JTokkitTokenEstimator(), 1.0);

    @Test
    void refusesToComposeAnAgentThatNamesAToolNobodyBound() {
        ChatClientAgentFactory factory = factory(mock(GuardedChatClientFactory.class));
        AgentSpec<String, String> spec = AgentSpec.of(new AgentId("probe"), String.class, String.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You are a probe.")
                .tools(new ToolId("lookup"))
                .userMessage(input -> input)
                .build();

        assertThatIllegalStateException().isThrownBy(() -> factory.create(spec, MemorySelector.none()))
                .withMessageContaining("lookup")
                .as("unknown tools fail at composition, not on the first request");
    }

    @Test
    void theFixedCostIsTheSystemPromptPlusTheOutputFormat() {
        AgentSpec<String, Verdict> typed = spec(Verdict.class);
        AgentSpec<String, String> text = spec(String.class);
        ResolvedModel model = model(32768, 1024);
        ContextSettings settings = ContextSettings.defaults();

        ContextBudget typedBudget = ChatClientAgentFactory.budget(typed, model, this.estimator, List.of(), settings);
        ContextBudget textBudget = ChatClientAgentFactory.budget(text, model, this.estimator, List.of(), settings);

        assertThat(typedBudget.fixed() - textBudget.fixed()).as("the JSON format instructions are part of every call")
                .isEqualTo(this.estimator.estimate(ChatClientAgentFactory.formatOf(typed, model)))
                .isPositive();
        assertThat(typedBudget.reserved()).isEqualTo(1024 + settings.safetyMarginTokens());
        assertThat(typedBudget.usable()).isEqualTo(16384);
    }

    @Test
    void toolsAddTheirSchemasAndReserveRoomForTheirResults() {
        AgentSpec<String, String> spec = spec(String.class);
        ResolvedModel model = model(32768, 1024);
        ContextSettings settings = ContextSettings.defaults();
        List<ToolCallback> tools = Arrays.asList(ToolCallbacks.from(new LookupTool()));

        ContextBudget without = ChatClientAgentFactory.budget(spec, model, this.estimator, List.of(), settings);
        ContextBudget with = ChatClientAgentFactory.budget(spec, model, this.estimator, tools, settings);

        assertThat(with.fixed()).isGreaterThan(without.fixed());
        assertThat(with.reserved() - without.reserved())
                .isEqualTo(settings.reservedToolCalls() * settings.toolResultMaxTokens());
    }

    @Test
    void anAgentThatCannotFitItsModelFailsAtComposition() {
        AgentSpec<String, Verdict> spec = spec(Verdict.class);
        ResolvedModel tiny = model(2048, 900);

        assertThatIllegalStateException()
                .isThrownBy(() -> ChatClientAgentFactory.budget(spec, tiny, this.estimator, List.of(),
                        ContextSettings.defaults()))
                .withMessageContaining("probe")
                .withMessageContaining("tiny-model");
    }

    @Test
    void aFallbackTheAgentCannotFitIsLeftOutWhileItsOwnModelMustFit() {
        GuardedChatClientFactory chatClients = mock(GuardedChatClientFactory.class);
        when(chatClients.builderFor(any())).thenAnswer(call -> ChatClient.builder(ScriptedChatModel.scripted()));
        ChatClientAgentFactory factory = factory(chatClients);
        AgentSpec<String, Verdict> spec = spec(Verdict.class);

        when(chatClients.candidates(any(), any(), any())).thenReturn(List.of(model(32768, 1024), model(2048, 900)));
        Agent<String, Verdict> agent = factory.create(spec, MemorySelector.none());

        assertThat(((ChatClientAgent<String, Verdict>) agent).order("ready?")).as("the tiny fallback was left out")
                .hasSize(1);

        when(chatClients.candidates(any(), any(), any())).thenReturn(List.of(model(2048, 900), model(32768, 1024)));
        assertThatIllegalStateException().isThrownBy(() -> factory.create(spec, MemorySelector.none()))
                .withMessageContaining("does not fit on model 'tiny-model'");
    }

    @Test
    void anAgentCostBudgetMustNameAKnownAgentAModelItRunsOnAndALimitOneRequestFits() {
        GuardedChatClientFactory chatClients = mock(GuardedChatClientFactory.class);
        when(chatClients.builderFor(any())).thenAnswer(call -> ChatClient.builder(ScriptedChatModel.scripted()));
        ModelProfile profile = ModelProfile.builder("priced-model").contextWindow(32768).maxOutputTokens(8192)
                .thinking(Thinking.NONE).prices(2.0, 10.0).build();
        when(chatClients.candidates(any(), any(), any())).thenReturn(List.of(new ResolvedModel(ModelRole.DECISION,
                ModelProvider.OLLAMA, "priced-model", profile, 1024, 0.0, null)));
        AgentSpec<String, Verdict> spec = spec(Verdict.class);

        assertThatIllegalStateException()
                .isThrownBy(() -> factory(chatClients, perCall("probe", "elsewhere", "1.00")).create(spec,
                        MemorySelector.none()))
                .withMessage("factory.models.agent-cost-budgets.[probe] names [elsewhere], but the agent runs only on "
                        + "[priced-model]");
        assertThatIllegalStateException()
                .isThrownBy(() -> factory(chatClients, perCall("probe", "priced-model", "0.01")).create(spec,
                        MemorySelector.none()))
                .withMessageStartingWith("factory.models.agent-cost-budgets.[probe].[priced-model].per-call is $0.01, "
                        + "but one request may cost $0.01")
                .withMessageEndingWith("and a reply of up to 1024");
        assertThat(factory(chatClients, perCall("probe", "priced-model", "0.05")).create(spec, MemorySelector.none()))
                .isNotNull();
        assertThatIllegalStateException()
                .isThrownBy(() -> factory(chatClients, perCall("nobody", "priced-model", "0.05"))
                        .requireKnownAgents(List.of(new AgentId("probe"))))
                .withMessageContaining("factory.models.agent-cost-budgets names [nobody]");
    }

    @Test
    void nativeStructuredOutputSendsNoFormatInstructions() {
        ModelProfile profile = ModelProfile.builder("native-model").contextWindow(32768).maxOutputTokens(4096)
                .nativeStructuredOutput(true).build();
        ResolvedModel model = new ResolvedModel(ModelRole.DESIGN, ModelProvider.ANTHROPIC, "native-model", profile,
                1024, null, null);

        assertThat(ChatClientAgentFactory.formatOf(spec(Verdict.class), model)).isEmpty();
    }

    private static ChatClientAgentFactory factory(GuardedChatClientFactory chatClients) {
        return factory(chatClients, TestAgents.router(ModelGate.open(), Clock.systemUTC()));
    }

    private static ChatClientAgentFactory factory(GuardedChatClientFactory chatClients, ModelRouter router) {
        return new ChatClientAgentFactory(chatClients, OfflineProviders.all(), new MappingToolBinder(List.of()),
                new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec(), JsonFixtures.MAPPER,
                new TokenEstimators(new JTokkitTokenEstimator()), ContextSettings.defaults(), List.of(),
                TestAgents.longTerm(), router, new FactoryMcpMetaConverter(), null);
    }

    /** A router whose only budget is {@code agent}'s per-call limit of {@code usd} on {@code model}. */
    private static ModelRouter perCall(String agent, String model, String usd) {
        return new ModelRouter(new ModelHealth(Clock.systemUTC()), new InMemoryTokenLedger(),
                new ModelRouter.Budgets(Map.of(), Map.of(),
                        Map.of(agent, Map.of(model, new AgentCostBudget(new BigDecimal(usd), null, null, null)))),
                RoutingSettings.defaults(), Map.of(), ModelGate.open(), OfflineProviders.classifier(),
                Clock.systemUTC());
    }

    private static <O> AgentSpec<String, O> spec(Class<O> output) {
        return AgentSpec.of(new AgentId("probe"), String.class, output)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You are a probe. ".repeat(20))
                .userMessage(input -> input)
                .build();
    }

    private static ResolvedModel model(int window, int maxTokens) {
        ModelProfile profile = ModelProfile.builder("tiny-model").contextWindow(window).maxOutputTokens(8192)
                .thinking(Thinking.NONE).build();
        return new ResolvedModel(ModelRole.DECISION, ModelProvider.OLLAMA, "tiny-model", profile, maxTokens, 0.0, null);
    }

    record Verdict(String status, double confidence, List<String> missing) {
    }
}
