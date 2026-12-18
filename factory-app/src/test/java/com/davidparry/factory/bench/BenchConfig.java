package com.davidparry.factory.bench;

import java.nio.file.Path;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.agent.NamedTool;
import com.davidparry.factory.adapter.improvement.ImprovementRunner;
import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.domain.agent.AgentBinding;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.LlmOptions;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.ToolId;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;

/**
 * The bench in a booted factory: the registry joined from the packs the context loaded, its
 * bindings and its tools, with each agent's first model as the context resolves it; the synthetic
 * MCP server the context's client joined; and the two runners.
 */
@TestConfiguration(proxyBeanMethods = false)
public class BenchConfig {

    @Bean
    AgentBenchRegistry agentBenchRegistry(ClasspathAgentPackLoader packs, List<AgentBinding<?, ?>> bindings,
            List<NamedTool> tools, GuardedChatClientFactory models, JsonMapper json) {
        Map<ToolId, Set<String>> names = new LinkedHashMap<>();
        tools.forEach(tool -> names.put(tool.id(), AgentBenchRegistry.toolNames(tool.callback().getClass())));
        return AgentBenchRegistry.load(AgentBenchRegistry.ROOT, packs.load(), bindings, names,
                pack -> firstModel(models, pack), json);
    }

    /** The model an agent runs on first: an improvement agent's as the improvement workflow resolves it. */
    static BenchEntry.Model firstModel(GuardedChatClientFactory models, AgentPack pack) {
        ResolvedModel first = pack.id().improvement()
                ? models.candidates(pack.id(), ModelRole.DECISION, LlmOptions.none()).getFirst()
                : models.candidates(pack.id(), pack.modelRole(), pack.llm()).getFirst();
        return new BenchEntry.Model(first.provider(), first.model());
    }

    @Bean(destroyMethod = "")
    SyntheticMcpServer syntheticMcpServer() {
        return SyntheticMcpServer.shared();
    }

    @Bean
    CatalogRunner catalogRunner(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec,
            PropositionRepository propositions, ImprovementStore store, Clock clock, JsonMapper json,
            SyntheticMcpServer mcp, @Value("${factory.sandbox.root:target/agent-sandbox}") String sandbox) {
        return new CatalogRunner(catalog, memory, codec, propositions, store, clock, json, mcp,
                Path.of(sandbox.strip()));
    }

    @Bean
    ImprovementRunner improvementRunner(ClasspathAgentPackLoader packs, ImprovementStore store, JsonMapper json,
            GuardedChatClientFactory models) {
        return new ImprovementRunner(packs, store, json, models);
    }
}
