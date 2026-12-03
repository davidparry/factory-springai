package com.davidparry.factory.config;

import java.time.Clock;
import java.util.Arrays;
import java.util.Map;

import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ResourceLoader;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.api.tool.Tool;
import com.embabel.agent.core.AgentPlatform;
import com.embabel.agent.core.AgentProcessRepository;
import com.embabel.agent.core.Budget;
import com.embabel.agent.spi.AgentProcessIdGenerator;
import com.embabel.agent.spi.ContextRepository;
import com.embabel.agent.spi.support.springai.SpringToolCallbackWrapper;
import com.embabel.common.ai.model.DecisionServiceRegistry;

import com.davidparry.factory.adapter.human.HumanLinks;
import com.davidparry.factory.adapter.pass.AgentPacks;
import com.davidparry.factory.adapter.pass.ContextPromotion;
import com.davidparry.factory.adapter.pass.EmbabelRuns;
import com.davidparry.factory.adapter.pass.HumanDesk;
import com.davidparry.factory.adapter.pass.HumanRequests;
import com.davidparry.factory.adapter.pass.PassEvents;
import com.davidparry.factory.adapter.pass.PassLimits;
import com.davidparry.factory.adapter.pass.PassListener;
import com.davidparry.factory.adapter.pass.PassSteps;
import com.davidparry.factory.adapter.pass.RunLearning;
import com.davidparry.factory.adapter.pass.RunLocks;
import com.davidparry.factory.adapter.pass.RunStates;
import com.davidparry.factory.adapter.pass.ScreenOverride;
import com.davidparry.factory.adapter.pass.StepMemory;
import com.davidparry.factory.adapter.pass.StepModels;
import com.davidparry.factory.adapter.pass.StepTools;
import com.davidparry.factory.adapter.pass.WorkIdProcessIds;
import com.davidparry.factory.adapter.screen.InputScreen;
import com.davidparry.factory.adapter.tools.BoardTools;
import com.davidparry.factory.adapter.tools.FactoryMcpMeta;
import com.davidparry.factory.adapter.tools.FactoryTools;
import com.davidparry.factory.adapter.tools.GuardedMcpTool;
import com.davidparry.factory.adapter.tools.ToolTrace;
import com.davidparry.factory.domain.agent.HumanRulebook;
import com.davidparry.factory.domain.run.KillSwitch;
import com.davidparry.factory.domain.run.RequestTokens;
import com.davidparry.factory.domain.run.RunArchive;
import com.davidparry.factory.domain.run.RunNotice;
import com.davidparry.factory.domain.run.Runs;

/**
 * Runs, as Embabel agent processes: the packs each step reads, the steps the {@code factory-pass}
 * agent's stages call, the run's budget and limits, the tools a step may call, and the
 * {@link Runs} that start, answer and resume a run by its work id, which is its process id.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({ RunProperties.class, GovernanceProperties.class, ContextProperties.class })
public class RunConfig {

    /** Every pack under {@code classpath:agents/}; a pack without its template fails startup. */
    @Bean
    AgentPacks agentPacks(ResourceLoader resources) {
        return AgentPacks.load(resources);
    }

    @Bean
    HumanRulebook humanRulebook(AgentPacks packs) {
        return packs.rulebook();
    }

    /** This process's kill switch, engaged at startup when {@code factory.governance.kill-switch} is set. */
    @Bean
    KillSwitch killSwitch(GovernanceProperties governance) {
        return new KillSwitch(governance.killSwitchEngaged());
    }

    @Bean
    PassLimits passLimits(KillSwitch killSwitch, Clock clock, RunProperties properties) {
        return new PassLimits(killSwitch, clock, properties.maxDuration());
    }

    /** The tokens, actions and dollars one run may spend before Embabel stops it. */
    @Bean
    Budget runBudget(RunProperties properties) {
        return properties.budget();
    }

    @Bean
    RunLocks runLocks() {
        return new RunLocks();
    }

    @Bean
    RunStates runStates(Clock clock) {
        return new RunStates(clock);
    }

    /**
     * A run's process id is its work id, so a work has one run, and its id finds it. It outranks
     * the random ids Embabel's platform configuration always declares.
     */
    @Bean
    @Primary
    AgentProcessIdGenerator workIdProcessIds() {
        return new WorkIdProcessIds();
    }

    @Bean
    HumanLinks humanLinks(ContextRepository contexts) {
        return new HumanLinks(contexts);
    }

    @Bean
    HumanRequests humanRequests(HumanRulebook rules, RequestTokens tokens, HumanLinks links, Clock clock,
            ObjectProvider<PassListener> listeners) {
        return new HumanRequests(rules, tokens, links, clock, listeners.getIfAvailable(PassListener::none));
    }

    @Bean
    BoardTools boardTools(AgentPlatform platform, JsonMapper json) {
        return new BoardTools(platform, json);
    }

    /**
     * The tools a pack may list, and every MCP tool the client discovered, each refused unless its
     * call carries the running agent. A pack listing a tool nobody binds fails startup.
     */
    @Bean
    StepTools stepTools(BoardTools board, ObjectProvider<SyncMcpToolCallbackProvider> mcp, AgentPacks packs,
            ContextProperties context, ObjectProvider<PassListener> listeners, ObjectProvider<ToolTrace> traces) {
        PassListener listener = listeners.getIfAvailable(PassListener::none);
        FactoryMcpMeta meta = new FactoryMcpMeta();
        FactoryTools tools = new FactoryTools(Map.of(BoardTools.ID, Tool.fromInstance(board)),
                () -> mcp.stream()
                        .flatMap(provider -> Arrays.stream(provider.getToolCallbacks()))
                        .map(callback -> (Tool) new GuardedMcpTool(new SpringToolCallbackWrapper(callback, meta),
                                listener::mcpCalled))
                        .toList(),
                context.maxCallsPerTool(), context.toolResultMaxTokens(), traces.getIfAvailable(ToolTrace::none));
        tools.requireBound(packs.all());
        return tools;
    }

    @Bean
    PassSteps passSteps(AgentPacks packs, InputScreen screen, RunProperties properties, PassLimits limits,
            HumanRequests requests, StepModels models, ObjectProvider<StepMemory> memory, StepTools tools,
            JsonMapper json, Clock clock, ObjectProvider<PassListener> listeners) {
        return new PassSteps(packs, screen, properties.settings(), limits, requests, models,
                memory.getIfAvailable(StepMemory::none), tools, json, clock,
                listeners.getIfAvailable(PassListener::none));
    }

    @Bean
    EmbabelRuns runs(AgentPlatform platform, AgentProcessRepository processes, ContextRepository contexts,
            PassLimits limits, Budget budget, RunStates states, RunLocks locks, Clock clock) {
        return new EmbabelRuns(platform, processes, contexts, limits, budget, states, locks, clock);
    }

    /** Lets a reviewer overrule the screen on one work, asking the screen's decision service outside a run. */
    @Bean
    ScreenOverride screenOverride(AgentPlatform platform, InputScreen screen, DecisionServiceRegistry registry,
            EmbabelRuns runs) {
        return new ScreenOverride(platform, screen, () -> registry.decisions().byRole(InputScreen.ROLE), runs);
    }

    @Bean
    ContextPromotion contextPromotion(ContextRepository contexts) {
        return new ContextPromotion(contexts);
    }

    /** What a run's waits and ends tell people, the archive, its contexts and long-term memory. */
    @Bean
    PassEvents passEvents(RunStates states, HumanDesk desk, RunNotice notice, RunArchive archive,
            ContextPromotion promotion, ObjectProvider<RunLearning> learning, JsonMapper json) {
        return new PassEvents(states, desk, notice, archive, promotion, learning.getIfAvailable(RunLearning::none),
                json);
    }
}
