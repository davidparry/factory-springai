package com.davidparry.factory.adapter.agent;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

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
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.MemorySelector;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.ToolContract;
import com.davidparry.factory.domain.agent.ToolId;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.ContextBudget;
import com.davidparry.factory.domain.model.ModelProfile;
import com.davidparry.factory.domain.model.Thinking;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.LookupTool;
import com.davidparry.factory.testsupport.OfflineProviders;
import com.davidparry.factory.testsupport.RecordingAgentObserver;
import com.davidparry.factory.testsupport.ScriptedChatModel;
import com.davidparry.factory.testsupport.TestAgents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PackAgentFactoryTest {

    private final CalibratedTokenEstimator estimator = new CalibratedTokenEstimator(new JTokkitTokenEstimator(), 1.0);

    @Test
    void refusesToComposeAnAgentThatNamesAToolNobodyBound() {
        PackAgentFactory factory = factory(mock(GuardedChatClientFactory.class));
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

        ContextBudget typedBudget = PackAgentFactory.budget(typed, model, this.estimator, List.of(), settings);
        ContextBudget textBudget = PackAgentFactory.budget(text, model, this.estimator, List.of(), settings);

        assertThat(typedBudget.fixed() - textBudget.fixed()).as("the JSON format instructions are part of every call")
                .isEqualTo(this.estimator.estimate(PackAgentFactory.formatOf(typed, model)))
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

        ContextBudget without = PackAgentFactory.budget(spec, model, this.estimator, List.of(), settings);
        ContextBudget with = PackAgentFactory.budget(spec, model, this.estimator, tools, settings);

        assertThat(with.fixed()).isGreaterThan(without.fixed());
        assertThat(with.reserved() - without.reserved())
                .isEqualTo(settings.reservedToolCalls() * settings.toolResultMaxTokens());
    }

    @Test
    void anAgentThatCannotFitItsModelFailsAtComposition() {
        AgentSpec<String, Verdict> spec = spec(Verdict.class);
        ResolvedModel tiny = model(2048, 900);

        assertThatIllegalStateException()
                .isThrownBy(() -> PackAgentFactory.budget(spec, tiny, this.estimator, List.of(),
                        ContextSettings.defaults()))
                .withMessageContaining("probe")
                .withMessageContaining("tiny-model");
    }

    @Test
    void aFallbackTheAgentCannotFitIsLeftOutWhileItsOwnModelMustFit() {
        GuardedChatClientFactory chatClients = mock(GuardedChatClientFactory.class);
        when(chatClients.builderFor(any())).thenAnswer(call -> ChatClient.builder(ScriptedChatModel.scripted()));
        PackAgentFactory factory = factory(chatClients);
        AgentSpec<String, Verdict> spec = spec(Verdict.class);

        when(chatClients.candidates(any(), any(), any())).thenReturn(List.of(model(32768, 1024), model(2048, 900)));
        Agent<String, Verdict> agent = factory.create(spec, MemorySelector.none());

        assertThat(((PackAgent<String, Verdict>) agent).order("ready?")).as("the tiny fallback was left out")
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
    void aCallPastAPackToolsMaximumIsAnsweredAndReportedWithItsModel() {
        ToolId lookupId = new ToolId("lookup");
        LookupTool lookup = new LookupTool();
        ScriptedChatModel chat = ScriptedChatModel.scripted()
                .respondsWithToolCall("lookup", "{\"id\":\"a\"}")
                .respondsWithToolCall("lookup", "{\"id\":\"b\"}")
                .respondsWith("done");
        GuardedChatClientFactory chatClients = mock(GuardedChatClientFactory.class);
        when(chatClients.builderFor(any())).thenAnswer(call -> ChatClient.builder(chat));
        when(chatClients.candidates(any(), any(), any())).thenReturn(List.of(model(32768, 1024)));
        RecordingAgentObserver observer = new RecordingAgentObserver();
        PackAgentFactory factory = new PackAgentFactory(chatClients, OfflineProviders.all(),
                new MappingToolBinder(List.of(new NamedTool(lookupId, lookup))),
                new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec(), JsonFixtures.MAPPER,
                new TokenEstimators(new JTokkitTokenEstimator()), ContextSettings.defaults(), List.of(observer),
                TestAgents.longTerm(), TestAgents.router(ModelGate.open(), Clock.systemUTC()),
                new FactoryMcpMetaConverter(), null);
        AgentSpec<String, String> spec = AgentSpec.of(new AgentId("probe"), String.class, String.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You are a probe.")
                .tools(lookupId)
                .toolContract(new ToolContract(Map.of(), Map.of(lookupId, 1)))
                .userMessage(input -> input)
                .build();

        String reply = factory.create(spec, MemorySelector.none()).run("look", new AgentSession(new WorkId("PRB-1")));

        assertThat(reply).isEqualTo("done");
        assertThat(lookup.ids()).as("the second lookup was past the maximum").containsExactly("a");
        assertThat(observer.refusals()).containsExactly("probe/tiny-model/lookup/tool-max");
    }

    @Test
    void theSpecServerStaysOffEveryAgent() {
        McpTool catalog = new McpTool("validate_spec");
        McpTool command = new McpTool("command_run");
        SyncMcpToolCallbackProvider provider = mock(SyncMcpToolCallbackProvider.class);
        when(provider.getToolCallbacks()).thenReturn(new ToolCallback[] { catalog, command });
        ScriptedChatModel chat = ScriptedChatModel.scripted().respondsWithToolCall("validate_spec", "{}")
                .respondsWith("done");
        GuardedChatClientFactory chatClients = mock(GuardedChatClientFactory.class);
        when(chatClients.builderFor(any())).thenAnswer(call -> ChatClient.builder(chat));
        when(chatClients.candidates(any(), any(), any())).thenReturn(List.of(model(32768, 1024)));
        PackAgentFactory factory = new PackAgentFactory(chatClients, OfflineProviders.all(),
                new MappingToolBinder(List.of()), new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec(),
                JsonFixtures.MAPPER, new TokenEstimators(new JTokkitTokenEstimator()), ContextSettings.defaults(),
                List.of(), TestAgents.longTerm(), TestAgents.router(ModelGate.open(), Clock.systemUTC()),
                new FactoryMcpMetaConverter(), provider);
        AgentSpec<String, String> catalogAgent = AgentSpec.of(AgentId.REQUIREMENTS_CATALOG, String.class, String.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You write the spec catalog.")
                .userMessage(input -> input)
                .build();

        assertThatThrownBy(() -> factory.create(catalogAgent, MemorySelector.none())
                .run("requirement", new AgentSession(new WorkId("REQ-1"))))
                        .isInstanceOf(IllegalStateException.class)
                        .hasMessageContaining("validate_spec");
        assertThat(catalog.calls).isZero();
        assertThat(command.calls).isZero();

        McpTool withheld = new McpTool("validate_spec");
        when(provider.getToolCallbacks()).thenReturn(new ToolCallback[] { withheld });
        ScriptedChatModel designChat = ScriptedChatModel.scripted().respondsWithToolCall("validate_spec", "{}")
                .respondsWith("done");
        when(chatClients.builderFor(any())).thenAnswer(call -> ChatClient.builder(designChat));
        AgentSpec<String, String> readiness = AgentSpec.of(AgentId.READINESS, String.class, String.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You are the readiness judge.")
                .userMessage(input -> input)
                .build();

        assertThatThrownBy(() -> factory.create(readiness, MemorySelector.none())
                .run("draft", new AgentSession(new WorkId("REQ-2"))))
                        .isInstanceOf(IllegalStateException.class)
                        .hasMessageContaining("validate_spec");
        assertThat(withheld.calls).isZero();
    }

    @Test
    void nativeStructuredOutputSendsNoFormatInstructions() {
        ModelProfile profile = ModelProfile.builder("native-model").contextWindow(32768).maxOutputTokens(4096)
                .nativeStructuredOutput(true).build();
        ResolvedModel model = new ResolvedModel(ModelRole.DESIGN, ModelProvider.ANTHROPIC, "native-model", profile,
                1024, null, null);

        assertThat(PackAgentFactory.formatOf(spec(Verdict.class), model)).isEmpty();
    }

    private static PackAgentFactory factory(GuardedChatClientFactory chatClients) {
        return factory(chatClients, TestAgents.router(ModelGate.open(), Clock.systemUTC()));
    }

    private static PackAgentFactory factory(GuardedChatClientFactory chatClients, ModelRouter router) {
        return new PackAgentFactory(chatClients, OfflineProviders.all(), new MappingToolBinder(List.of()),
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

    private static final class McpTool implements ToolCallback {

        private final String name;

        private int calls;

        private McpTool(String name) {
            this.name = name;
        }

        @Override
        public ToolDefinition getToolDefinition() {
            return ToolDefinition.builder().name(this.name).description(this.name).inputSchema("{}").build();
        }

        @Override
        public String call(String toolInput) {
            return this.call(toolInput, null);
        }

        @Override
        public String call(String toolInput, ToolContext toolContext) {
            this.calls++;
            return "ok";
        }
    }
}
