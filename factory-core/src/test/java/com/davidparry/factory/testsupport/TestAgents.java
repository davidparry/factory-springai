package com.davidparry.factory.testsupport;

import java.time.Clock;
import java.util.List;
import java.util.Map;

import org.springframework.ai.chat.client.ChatClient;

import com.davidparry.factory.adapter.agent.AgentRuntime;
import com.davidparry.factory.adapter.agent.ContextSettings;
import com.davidparry.factory.adapter.agent.ModelCandidate;
import com.davidparry.factory.adapter.llm.CalibratedTokenEstimator;
import com.davidparry.factory.adapter.llm.InMemoryTokenLedger;
import com.davidparry.factory.adapter.llm.JTokkitTokenEstimator;
import com.davidparry.factory.adapter.llm.ModelGate;
import com.davidparry.factory.adapter.llm.ModelHealth;
import com.davidparry.factory.adapter.llm.ModelRouter;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.adapter.llm.RoutingSettings;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.ContextPlanner;
import com.davidparry.factory.domain.agent.ManifestPolicy;
import com.davidparry.factory.domain.agent.MemoryComposer;
import com.davidparry.factory.domain.agent.MemoryRollout;
import com.davidparry.factory.domain.agent.MemorySelector;
import com.davidparry.factory.domain.longterm.LongTermMemory;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.model.ContextBudget;

/** What {@code PackAgentFactory} hands an agent, for agents built by hand around scripted models. */
public final class TestAgents {

    private TestAgents() {
    }

    /**
     * A new estimator for each agent: an estimator learns from every reported prompt, so a shared one
     * would let one test's scripted usage scale the estimates of the tests after it.
     */
    public static CalibratedTokenEstimator estimator() {
        return new CalibratedTokenEstimator(new JTokkitTokenEstimator(), 1.0);
    }

    /** No budgets, the default cooldowns and order, and {@code gate}. */
    public static ModelRouter router(ModelGate gate, Clock clock) {
        return new ModelRouter(new ModelHealth(clock), new InMemoryTokenLedger(), ModelRouter.Budgets.none(),
                RoutingSettings.defaults(), Map.of(), gate, OfflineProviders.classifier(), clock);
    }

    /** Default settings, an open gate and long-term memory that holds nothing. */
    public static AgentRuntime runtime(AgentObserver observer) {
        return runtime(observer, longTerm(), router(ModelGate.open(), Clock.systemUTC()));
    }

    /** Each attempt is written with its memory pack's manifest. */
    public static AgentRuntime runtime(AgentObserver observer, LongTermMemory longTerm, ModelRouter router) {
        return runtime(observer, longTerm, router, ManifestPolicy.onAttempt());
    }

    public static AgentRuntime runtime(AgentObserver observer, LongTermMemory longTerm, ModelRouter router,
            ManifestPolicy manifests) {
        return new AgentRuntime(ContextSettings.defaults(), observer,
                MemoryComposer.standard(longTerm, List.of(), manifests, MemoryRollout.none()), router);
    }

    public static LongTermMemory longTerm() {
        return new LongTermMemory(new InMemoryPropositionRepository(), Clock.systemUTC(), LongTermSettings.defaults());
    }

    /** The board and long-term memory that holds nothing, with each attempt written with its manifest. */
    public static MemoryComposer composer() {
        return MemoryComposer.standard(longTerm(), List.of(), ManifestPolicy.onAttempt(), MemoryRollout.none());
    }

    /** One model with no profile and no window, so nothing is routed or measured. */
    public static List<ModelCandidate> unprofiled(ChatClient client) {
        CalibratedTokenEstimator estimator = estimator();
        return List.of(new ModelCandidate(null, client, ContextBudget.unbounded(), estimator, planner(estimator)));
    }

    public static ModelCandidate candidate(ResolvedModel model, ChatClient client, ContextBudget budget) {
        CalibratedTokenEstimator estimator = estimator();
        return new ModelCandidate(model, client, budget, estimator, planner(estimator));
    }

    private static ContextPlanner planner(CalibratedTokenEstimator estimator) {
        return new ContextPlanner(estimator, MemorySelector.none());
    }
}
