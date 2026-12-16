package com.davidparry.factory.adapter.agent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.llm.CalibratedTokenEstimator;
import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.ModelRouter;
import com.davidparry.factory.adapter.llm.Providers;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.adapter.llm.TokenEstimators;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.ContextPlanner;
import com.davidparry.factory.domain.agent.MemorySelector;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.ToolId;
import com.davidparry.factory.domain.longterm.LongTermMemory;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.model.ContextBudget;
import com.davidparry.factory.domain.run.PromptScreen;

/**
 * Turns an {@link AgentSpec} into a {@link PackAgent}: a model client for each model the
 * agent may run on, plus the board and its codec.
 *
 * <p>Each tool's result is cut to the tool-result cap, then read by the screen that reads the
 * requirements before the model reads it; see {@link ScreenedToolCallback}.
 *
 * <p>Composition is also where the agent's fixed cost is measured on each model: system prompt with
 * skills, tool schemas and output format instructions. An agent whose fixed cost plus reserved room
 * does not fit its own model's usable window fails here, at startup, instead of on its first
 * request. A fallback it does not fit is left out for that agent, with a warning.
 */
@Component
public class PackAgentFactory {

    private static final Logger log = LoggerFactory.getLogger(PackAgentFactory.class);

    private final GuardedChatClientFactory chatClients;

    private final Providers providers;

    private final ToolBinder toolBinder;

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final JsonMapper json;

    private final TokenEstimators estimators;

    private final ContextSettings settings;

    private final AgentRuntime runtime;

    private final FactoryMcpMetaConverter mcpMeta;

    private final SyncMcpToolCallbackProvider mcpTools;

    private final SpecTools specTools;

    private final SessionCliTools cli;

    PackAgentFactory(GuardedChatClientFactory chatClients, Providers providers, ToolBinder toolBinder,
            MemoryStore memory, MemoryCodec codec, JsonMapper json, TokenEstimators estimators, ContextSettings settings,
            List<AgentObserver> observers, LongTermMemory longTerm, ModelRouter router, FactoryMcpMetaConverter mcpMeta,
            SyncMcpToolCallbackProvider mcpTools) {
        this(chatClients, providers, toolBinder, memory, codec, json, estimators, settings, observers, longTerm, router,
                mcpMeta, mcpTools, SpecTools.NONE, SessionCliTools.none(), new PromptScreen());
    }

    /** {@code screens} supplies the screen that reads the requirements; without one, the fixed list alone. */
    @Autowired
    PackAgentFactory(GuardedChatClientFactory chatClients, Providers providers, ToolBinder toolBinder,
            MemoryStore memory, MemoryCodec codec, JsonMapper json, TokenEstimators estimators, ContextSettings settings,
            List<AgentObserver> observers, LongTermMemory longTerm, ModelRouter router, FactoryMcpMetaConverter mcpMeta,
            SyncMcpToolCallbackProvider mcpTools, SpecTools specTools, SessionCliTools cli,
            ObjectProvider<PromptScreen> screens) {
        this(chatClients, providers, toolBinder, memory, codec, json, estimators, settings, observers, longTerm, router,
                mcpMeta, mcpTools, specTools, cli, screens.getIfAvailable(PromptScreen::new));
    }

    PackAgentFactory(GuardedChatClientFactory chatClients, Providers providers, ToolBinder toolBinder,
            MemoryStore memory, MemoryCodec codec, JsonMapper json, TokenEstimators estimators, ContextSettings settings,
            List<AgentObserver> observers, LongTermMemory longTerm, ModelRouter router, FactoryMcpMetaConverter mcpMeta,
            SyncMcpToolCallbackProvider mcpTools, SpecTools specTools, SessionCliTools cli, PromptScreen screen) {
        this.chatClients = Objects.requireNonNull(chatClients, "chatClients");
        this.providers = Objects.requireNonNull(providers, "providers");
        this.toolBinder = Objects.requireNonNull(toolBinder, "toolBinder");
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.json = Objects.requireNonNull(json, "json");
        this.estimators = Objects.requireNonNull(estimators, "estimators");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.runtime = new AgentRuntime(settings, AgentObserver.all(observers), longTerm, router, screen);
        this.mcpMeta = Objects.requireNonNull(mcpMeta, "mcpMeta");
        this.mcpTools = mcpTools;
        this.specTools = Objects.requireNonNull(specTools, "specTools");
        this.cli = Objects.requireNonNull(cli, "cli");
    }

    /**
     * The agent for {@code spec}, with its pack tools and the MCP tools {@link SpecMcpTools} keeps,
     * on each of its models it fits; {@code selector} chooses its memory when more is eligible than
     * its budget holds.
     */
    public <I, O> Agent<I, O> create(AgentSpec<I, O> spec, MemorySelector selector) {
        Objects.requireNonNull(selector, "selector");
        List<Object> toolObjects = this.toolBinder.bind(spec.tools());
        List<ToolCallback> mcp = this.mcpCallbacks();
        List<ResolvedModel> models = this.chatClients.candidates(spec.id(), spec.modelRole(), spec.llm());
        List<ModelCandidate> candidates = new ArrayList<>();
        for (ResolvedModel model : models) {
            CalibratedTokenEstimator estimator = this.estimators.forModel(model);
            List<ToolCallback> tools = new ArrayList<>(packTools(spec, model, estimator, toolObjects, this.runtime));
            tools.addAll(serverTools(spec, model, estimator, mcp));
            ContextBudget budget;
            try {
                budget = budget(spec, model, estimator, tools, this.settings);
            }
            catch (IllegalStateException doesNotFit) {
                if (candidates.isEmpty()) {
                    throw doesNotFit;
                }
                log.warn("Agent '{}' leaves out fallback model '{}': {}", spec.id(), model.model(),
                        doesNotFit.getMessage());
                continue;
            }
            candidates.add(candidate(spec, selector, model, estimator, tools, budget));
        }
        this.runtime.router().requireRunsOn(spec.id(), candidates.stream().map(ModelCandidate::model).toList());
        return new PackAgent<>(spec, candidates, this.memory, this.codec, this.json, this.runtime, this.specTools);
    }

    /**
     * {@code spec}'s agent on {@code model} alone, for {@link ReadinessCanary}: it writes to
     * {@code board}, only {@code observer} hears its calls, and it has its pack's tools but no MCP or
     * command-line tool, so a check changes nothing outside that board. Its calls still count against
     * the model's budgets and the agent's, and reach a model the canary took out of routing, so a
     * check can pass it again.
     */
    <I, O> Agent<I, O> canary(AgentSpec<I, O> spec, ResolvedModel model, MemoryStore board, AgentObserver observer) {
        AgentRuntime runtime = new AgentRuntime(this.settings, observer, this.runtime.longTerm(),
                this.runtime.router().forCanary(), this.runtime.screen());
        CalibratedTokenEstimator estimator = this.estimators.forModel(model);
        List<ToolCallback> tools = packTools(spec, model, estimator, this.toolBinder.bind(spec.tools()), runtime);
        ModelCandidate candidate = candidate(spec, MemorySelector.none(), model, estimator, tools,
                budget(spec, model, estimator, tools, this.settings));
        return new PackAgent<>(spec, List.of(candidate), board, this.codec, this.json, runtime, SpecTools.NONE);
    }

    /** The pack's tools on {@code model}, each capped, screened and counted, refusals heard by {@code runtime}. */
    private List<ToolCallback> packTools(AgentSpec<?, ?> spec, ResolvedModel model, CalibratedTokenEstimator estimator,
            List<Object> toolObjects, AgentRuntime runtime) {
        List<ToolCallback> tools = new ArrayList<>();
        for (int i = 0; i < toolObjects.size(); i++) {
            ToolId toolId = spec.tools().get(i);
            for (ToolCallback callback : ToolCallbacks.from(toolObjects.get(i))) {
                tools.add(new CountedToolCallback(screened(capped(callback, estimator), spec.id(), model.model(),
                        toolId.value(), runtime), toolId, spec.toolContract().maximum(toolId),
                        refused -> runtime.observer().toolRefused(spec.id(), model.model(), refused.value(),
                                ReasonCode.TOOL_MAX)));
            }
        }
        return tools;
    }

    /**
     * The MCP tools {@link SpecMcpTools} keeps for {@code spec}, then the command line's when it keeps
     * that too, each capped and screened. A spec tool comes only from a checkout's own spec server,
     * which makes each call {@code by: automatic}; one a server configured for the whole factory
     * offers is not given, since through it an agent could record a person's approval.
     */
    private List<ToolCallback> serverTools(AgentSpec<?, ?> spec, ResolvedModel model,
            CalibratedTokenEstimator estimator, List<ToolCallback> mcp) {
        List<ToolCallback> tools = new ArrayList<>();
        for (ToolCallback callback : mcp) {
            String name = callback.getToolDefinition().name();
            if (!SpecMcpTools.spec(name) && SpecMcpTools.attach(spec.id(), name)) {
                tools.add(screened(capped(callback, estimator), spec.id(), model.model(), name, this.runtime));
            }
        }
        for (ToolCallback callback : ToolCallbacks.from(this.cli)) {
            String name = callback.getToolDefinition().name();
            if (SpecMcpTools.attach(spec.id(), name)) {
                tools.add(screened(capped(callback, estimator), spec.id(), model.model(), name, this.runtime));
            }
        }
        return tools;
    }

    private ModelCandidate candidate(AgentSpec<?, ?> spec, MemorySelector selector, ResolvedModel model,
            CalibratedTokenEstimator estimator, List<ToolCallback> tools, ContextBudget budget) {
        this.runtime.router().requireAffordable(spec.id(), model, budget.fixed());
        List<Advisor> advisors = new ArrayList<>();
        advisors.add(new CallGuardAdvisor(this.providers.require(model.provider())));
        if (!spec.toolContract().isEmpty()) {
            advisors.add(new ToolContractAdvisor(spec.toolContract()));
        }
        ChatClient.Builder builder = this.chatClients.builderFor(model)
                .defaultSystem(spec.composedSystemPrompt())
                .defaultAdvisors(advisors);
        if (!tools.isEmpty()) {
            builder.defaultToolCallbacks(tools);
        }
        return new ModelCandidate(model, builder.build(), budget, estimator, new ContextPlanner(estimator, selector));
    }

    private ToolCallback capped(ToolCallback callback, CalibratedTokenEstimator estimator) {
        return new CappedToolCallback(callback, estimator, this.settings.toolResultMaxTokens());
    }

    /** {@code callback} with its result screened; a withheld result is a guardrail violation on {@code tool}. */
    private static ToolCallback screened(ToolCallback callback, AgentId agent, String model, String tool,
            AgentRuntime runtime) {
        return new ScreenedToolCallback(callback, runtime.screen(),
                reason -> runtime.observer().toolRefused(agent, model, tool, reason));
    }

    /**
     * MCP tools the client discovered, each wrapped so a call is refused before {@code callTool}
     * unless {@code _meta} carries the running agent. Empty when no server is configured.
     * {@code mcpTools} is null in tests that build the factory by hand.
     */
    private List<ToolCallback> mcpCallbacks() {
        if (this.mcpTools == null) {
            return List.of();
        }
        return Arrays.stream(this.mcpTools.getToolCallbacks())
                .map(callback -> (ToolCallback) new TracedMcpToolCallback(callback, this.mcpMeta))
                .toList();
    }

    /**
     * Fails when {@code factory.models.agents} overrides, or {@code factory.models.agent-cost-budgets}
     * limits, an agent that no pack defines.
     */
    public void requireKnownAgents(Collection<AgentId> agents) {
        this.chatClients.requireKnownAgents(agents);
        this.runtime.router().requireKnownAgents(agents);
    }

    static ContextBudget budget(AgentSpec<?, ?> spec, ResolvedModel model, CalibratedTokenEstimator estimator,
            List<ToolCallback> tools, ContextSettings settings) {
        int fixed = 2 * PromptTokens.PER_MESSAGE + estimator.estimate(spec.composedSystemPrompt())
                + PromptTokens.tools(estimator, tools) + estimator.estimate(formatOf(spec, model));
        int reserved = model.maxTokens() + (tools.isEmpty() ? 0
                : settings.reservedToolCalls() * settings.toolResultMaxTokens()) + settings.safetyMarginTokens();
        return ContextBudget.plan(spec.id().value(), model.model(), model.profile().usable(), fixed, reserved);
    }

    /** The format instructions appended to the user message; none for text or native structured output. */
    static String formatOf(AgentSpec<?, ?> spec, ResolvedModel model) {
        if (spec.outputType().equals(String.class) || model.profile().nativeStructuredOutput()) {
            return "";
        }
        return new BeanOutputConverter<>(spec.outputType()).getFormat();
    }
}
