package com.davidparry.factory.adapter.agent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentBinding;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.ContextSelection;
import com.davidparry.factory.domain.agent.MemorySelectionRequest;
import com.davidparry.factory.domain.agent.MemorySelector;

/**
 * Joins each classpath pack to its Java binding and has {@link PackAgentFactory} build the
 * agent. A pack without a binding, or a binding without a pack, fails startup so an agent is never
 * half-defined, and so does a check the pack or its profile requires that neither the binding's
 * guard nor the pack's own tool contract or {@code human} rules enforce. An improvement pack is
 * known, so a model override can name it, and it is not composed: it runs in the improvement
 * workflow.
 *
 * <p>The {@code memory-selector} agent is composed first, with no selector of its own because
 * choosing its own memory with itself would never end, and then chooses memory for every other
 * agent.
 */
@Component
public class AgentComposer {

    private final ClasspathAgentPackLoader packs;

    private final PackAgentFactory factory;

    AgentComposer(ClasspathAgentPackLoader packs, PackAgentFactory factory) {
        this.packs = packs;
        this.factory = factory;
    }

    /** The agent of every pack and its binding, in the order of the packs' ids. */
    public List<Agent<?, ?>> compose(List<AgentBinding<?, ?>> bindings) {
        List<AgentPack> loaded = this.packs.load();
        this.factory.requireKnownAgents(loaded.stream().map(AgentPack::id).toList());
        List<AgentPack> workflow = loaded.stream().filter(pack -> !pack.id().improvement()).toList();
        Map<AgentId, AgentBinding<?, ?>> byId = indexBindings(bindings);
        requireSameIds(workflow, byId);
        requireBoundChecks(workflow, byId);
        Map<AgentId, Agent<?, ?>> agents = new LinkedHashMap<>();
        MemorySelector selector = MemorySelector.none();
        for (AgentPack pack : workflow) {
            if (pack.id().equals(AgentId.MEMORY_SELECTOR)) {
                Agent<?, ?> agent = create(pack, byId.get(pack.id()), MemorySelector.none());
                agents.put(pack.id(), agent);
                selector = new AgentMemorySelector(new DefaultAgentCatalog(List.of(agent))
                        .require(AgentId.MEMORY_SELECTOR, MemorySelectionRequest.class, ContextSelection.class));
            }
        }
        for (AgentPack pack : workflow) {
            if (!agents.containsKey(pack.id())) {
                agents.put(pack.id(), create(pack, byId.get(pack.id()), selector));
            }
        }
        return workflow.stream().<Agent<?, ?>>map(pack -> agents.get(pack.id())).toList();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private Agent<?, ?> create(AgentPack pack, AgentBinding binding, MemorySelector selector) {
        AgentSpec spec = AgentSpec.compose(pack, binding);
        return this.factory.create(spec, selector);
    }

    private static Map<AgentId, AgentBinding<?, ?>> indexBindings(List<AgentBinding<?, ?>> bindings) {
        Map<AgentId, AgentBinding<?, ?>> byId = new LinkedHashMap<>();
        for (AgentBinding<?, ?> binding : bindings) {
            AgentBinding<?, ?> previous = byId.put(binding.id(), binding);
            if (previous != null) {
                throw new IllegalStateException("Duplicate agent binding for '%s'".formatted(binding.id()));
            }
        }
        return Map.copyOf(byId);
    }

    /** Fails, naming every agent and check, when a check a pack requires is bound to nothing. */
    private static void requireBoundChecks(List<AgentPack> packs, Map<AgentId, AgentBinding<?, ?>> bindings) {
        List<String> unbound = new ArrayList<>();
        for (AgentPack pack : packs) {
            pack.unboundChecks(bindings.get(pack.id()).guard())
                    .forEach(check -> unbound.add("'%s' requires '%s'".formatted(pack.id(), check)));
        }
        if (!unbound.isEmpty()) {
            throw new IllegalStateException(
                    "Agent packs require checks that nothing enforces: " + String.join("; ", unbound));
        }
    }

    private static void requireSameIds(List<AgentPack> packs, Map<AgentId, AgentBinding<?, ?>> bindings) {
        var packIds = packs.stream().map(AgentPack::id).collect(Collectors.toSet());
        var bindingIds = bindings.keySet();
        if (!packIds.equals(bindingIds)) {
            throw new IllegalStateException(
                    "Agent packs and Java bindings must match. Packs: %s. Bindings: %s".formatted(packIds,
                            bindingIds));
        }
    }
}
