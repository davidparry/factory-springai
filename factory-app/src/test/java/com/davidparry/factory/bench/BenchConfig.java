package com.davidparry.factory.bench;

import java.time.Clock;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.api.common.ExecutingOperationContext;
import com.embabel.agent.api.tool.Tool;
import com.embabel.agent.core.AgentPlatform;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.improvement.ImprovementRunner;
import com.davidparry.factory.adapter.llm.ModelCatalog;
import com.davidparry.factory.adapter.llm.ModelSettings;
import com.davidparry.factory.adapter.pass.AgentPack;
import com.davidparry.factory.adapter.pass.AgentPacks;
import com.davidparry.factory.adapter.tools.BoardTools;
import com.davidparry.factory.domain.improvement.ImprovementStore;

/**
 * The bench in a booted factory: the registry joined from the packs the context loaded and the names
 * of the board's tools, with each agent's first model as the catalog lists it; the synthetic MCP
 * server the context's client joined; the events each case's process publishes; and the two runners.
 */
@TestConfiguration(proxyBeanMethods = false)
public class BenchConfig {

    @Bean
    AgentBenchRegistry agentBenchRegistry(AgentPacks packs, BoardTools board, ModelCatalog catalog, JsonMapper json) {
        Set<String> boardTools = Tool.fromInstance(board).stream().map(tool -> tool.getDefinition().getName())
                .collect(Collectors.toCollection(TreeSet::new));
        return AgentBenchRegistry.load(AgentBenchRegistry.ROOT, packs.all(), Map.of(BoardTools.ID, boardTools),
                pack -> firstModel(catalog, pack), json);
    }

    /** The model an agent runs on first: its own when the catalog names one, else its role's. */
    static BenchEntry.Model firstModel(ModelCatalog catalog, AgentPack pack) {
        ModelSettings first = catalog.candidates(pack.id().value(), pack.role()).getFirst();
        return new BenchEntry.Model(first.provider(), first.model());
    }

    @Bean(destroyMethod = "")
    SyntheticMcpServer syntheticMcpServer() {
        return SyntheticMcpServer.shared();
    }

    @Bean
    BenchEvents benchEvents(JsonMapper json) {
        return new BenchEvents(json);
    }

    @Bean
    PassRunner passRunner(AgentPlatform platform, PropositionRepository propositions, BenchEvents events,
            SyntheticMcpServer mcp, JsonMapper json, Clock clock) {
        return new PassRunner(platform, propositions, events, mcp, json, clock);
    }

    @Bean
    ImprovementRunner improvementRunner(ImprovementStore store, JsonMapper json, AgentPacks packs,
            ObjectProvider<ExecutingOperationContext> contexts) {
        return new ImprovementRunner(store, json, packs, contexts::getObject);
    }
}
