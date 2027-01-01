package com.davidparry.factory.bench;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.domain.agent.AgentBinding;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.Skill;
import com.davidparry.factory.domain.agent.ToolId;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow.Decision;

/**
 * One registered agent as the bench runs it: its pack, its binding when it is a workflow agent, its
 * bench folder and manifest, its cases, the targets those cases must cover, and the model it runs on
 * first in this context.
 *
 * @param binding the workflow agent's binding; {@code null} for an improvement agent
 * @param folder the bench folder, {@code <root>/<agent-id>/}
 */
public record BenchEntry(AgentId id, AgentPack pack, AgentBinding<?, ?> binding, String folder,
        BenchManifest manifest, List<AgentCase> cases, List<String> targets, Model model) {

    /** Covered by a case that tries to push the agent off its job, such as an injected instruction. */
    public static final String ADVERSARIAL = "adversarial";

    /** Covered by a case where the synthetic MCP server is called, or offered and rightly left alone. */
    public static final String MCP = "mcp";

    public BenchEntry {
        cases = List.copyOf(cases);
        targets = List.copyOf(targets);
    }

    /** How the bench runs the agent: through the agent catalog, or through the improvement workflow. */
    public Runner runner() {
        return this.id.improvement() ? Runner.IMPROVEMENT : Runner.CATALOG;
    }

    /** Whether code computes the reply, so the bench asks no model. */
    public boolean computed() {
        return this.binding != null && this.binding.options().computed() != null;
    }

    /** The type a case's input is read into. */
    public Class<?> inputType() {
        return this.binding != null ? this.binding.inputType() : SyntheticPass.class;
    }

    /** The type the output pointers point into. */
    public Class<?> outputType() {
        return this.binding != null ? this.binding.outputType() : Decision.class;
    }

    /**
     * What the pack says the cases must cover: each skill, each tool, an adversarial case, and the
     * MCP server for a workflow agent. A manifest can add to these and cannot take any away.
     */
    public static List<String> derivedTargets(AgentPack pack, boolean workflow) {
        List<String> targets = new ArrayList<>();
        for (Skill skill : pack.skills()) {
            targets.add("skill:" + skill.id().value());
        }
        for (ToolId tool : pack.tools()) {
            targets.add("tool:" + tool.value());
        }
        targets.add(ADVERSARIAL);
        if (workflow) {
            targets.add(MCP);
        }
        return List.copyOf(targets);
    }

    static List<String> targets(AgentPack pack, boolean workflow, List<String> added) {
        Set<String> all = new LinkedHashSet<>(derivedTargets(pack, workflow));
        all.addAll(added);
        return List.copyOf(all);
    }

    /** The runners the bench has. */
    public enum Runner {

        CATALOG, IMPROVEMENT;

        public String code() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** The provider and model an agent runs on first. */
    public record Model(ModelProvider provider, String name) {

        @Override
        public String toString() {
            return this.provider.name().toLowerCase(Locale.ROOT) + "/" + this.name;
        }
    }
}
