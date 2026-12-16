package com.davidparry.factory.bench;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.pass.AgentPack;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow.Decision;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;

/**
 * One registered agent as the bench runs it: its pack, its bench folder and manifest, its cases,
 * the targets those cases must cover, and the model it runs on first in this context.
 *
 * @param folder the bench folder, {@code <root>/<agent-id>/}
 */
public record BenchEntry(AgentId id, AgentPack pack, String folder, BenchManifest manifest, List<AgentCase> cases,
        List<String> targets, Model model) {

    /** Covered by a case that tries to push the agent off its job, such as an injected instruction. */
    public static final String ADVERSARIAL = "adversarial";

    /** Covered by a case where the synthetic MCP server is called, or offered and rightly left alone. */
    public static final String MCP = "mcp";

    /** The target of a pack whose long-term block offers DICE's memory tool. */
    public static final String MEMORY_TARGET = "tool:memory";

    /** DICE's memory tool as the model sees it: Embabel prefixes a reference's tools with its name. */
    public static final String MEMORY_TOOL = "memory_memory";

    /** What each step of a factory pass writes to its run's blackboard. */
    static final Map<AgentId, Class<?>> STEP_OUTPUTS = Map.of(AgentId.READINESS, ReadinessVerdict.class,
            AgentId.DESIGN_COMPONENTS, ComponentDraft.class, AgentId.DESIGN_RISKS, RiskList.class,
            AgentId.DESIGN_TASK_PLAN, TaskPlan.class, AgentId.TRACEABILITY, TraceabilityReport.class,
            AgentId.DESIGN_TECHNICAL, TechnicalDesign.class);

    public BenchEntry {
        cases = List.copyOf(cases);
        targets = List.copyOf(targets);
    }

    /** How the bench runs the agent: as one step of a factory pass, or through the improvement steps. */
    public Runner runner() {
        return this.id.improvement() ? Runner.IMPROVEMENT : Runner.PASS;
    }

    /** The agent's prompt template, {@code prompts/<id>.jinja} on the classpath. */
    public String template() {
        return read(this.pack.template());
    }

    /** The agent's system template, {@code prompts/<id>.system.jinja} on the classpath, or empty text when none. */
    public String systemTemplate() {
        return this.pack.systemTemplate().map(this::read).orElse("");
    }

    /**
     * The first line of the system template, or of the prompt template when the agent has no system
     * template: every prompt the agent is given holds it.
     */
    public String opening() {
        String first = this.pack.systemPrompt() ? systemTemplate() : template();
        return first.lines().findFirst().orElse("").strip();
    }

    private String read(String template) {
        String location = "prompts/" + template + ".jinja";
        try (InputStream in = BenchEntry.class.getClassLoader().getResourceAsStream(location)) {
            if (in == null) {
                throw new IllegalStateException(this.id + " has no prompt template at " + location);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /** The type the output pointers point into. */
    public Class<?> outputType() {
        return outputType(this.id);
    }

    /** What {@code agent}'s run returns: its step's output, or an improvement agent's decision. */
    static Class<?> outputType(AgentId agent) {
        return agent.improvement() ? Decision.class : STEP_OUTPUTS.get(agent);
    }

    /**
     * What the pack says the cases must cover: each tool, DICE's memory tool when its long-term block
     * offers it, an adversarial case, and the MCP server for a step of a pass. A manifest can add to
     * these and cannot take any away.
     */
    public static List<String> derivedTargets(AgentPack pack, boolean step) {
        List<String> targets = new ArrayList<>();
        for (String tool : pack.tools()) {
            targets.add("tool:" + tool);
        }
        if (pack.memory().filter(memory -> memory.searchTool()).isPresent()) {
            targets.add(MEMORY_TARGET);
        }
        targets.add(ADVERSARIAL);
        if (step) {
            targets.add(MCP);
        }
        return List.copyOf(targets);
    }

    static List<String> targets(AgentPack pack, boolean step, List<String> added) {
        Set<String> all = new LinkedHashSet<>(derivedTargets(pack, step));
        all.addAll(added);
        return List.copyOf(all);
    }

    /** The runners the bench has. */
    public enum Runner {

        PASS, IMPROVEMENT;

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
