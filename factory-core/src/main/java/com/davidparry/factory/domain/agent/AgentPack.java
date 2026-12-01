package com.davidparry.factory.domain.agent;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

import com.davidparry.factory.domain.longterm.LongTermReference;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryRead;

/**
 * Policy loaded from one pack directory under {@code agents/}: model role, model settings, prompt,
 * skills, tools, memories, scope, and the rules that ask a person. The scope says what the agent
 * accepts; with a screen model, the prompt screen judges text sent to the factory against the scope
 * of {@code readiness}, the agent that reads that text first.
 *
 * <p>This is not the connector. The connector is {@link Agent}.
 *
 * @param longTerm the long-term memory the agent sees, or {@code null} for none
 * @param llm what the agent asks of its model, over its category's default
 * @param toolContract how many times each tool must run, or none
 * @param scope what the agent accepts, such as "software requirements for a product", which text
 *        sent to the factory is screened against when this agent reads it first; or {@code null}
 *        for none
 * @param human the rules that ask a person to review or decide on the agent's step; none when the
 *        pack has no {@code human} block
 */
public record AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools,
        List<MemoryRead> reads, List<MemoryId> writeMemories, LongTermReference longTerm, LlmOptions llm,
        ToolContract toolContract, String scope, HumanRules human) {

    /** A pack without long-term memory, model settings, a tool contract or a scope. */
    public AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools,
            List<MemoryRead> reads, List<MemoryId> writeMemories) {
        this(id, modelRole, systemPrompt, skills, tools, reads, writeMemories, null, null, null, null, null);
    }

    /** A pack without a tool contract or a scope. */
    public AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools,
            List<MemoryRead> reads, List<MemoryId> writeMemories, LongTermReference longTerm, LlmOptions llm) {
        this(id, modelRole, systemPrompt, skills, tools, reads, writeMemories, longTerm, llm, null, null, null);
    }

    /** A pack without {@code human} rules. */
    public AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools,
            List<MemoryRead> reads, List<MemoryId> writeMemories, LongTermReference longTerm, LlmOptions llm,
            ToolContract toolContract, String scope) {
        this(id, modelRole, systemPrompt, skills, tools, reads, writeMemories, longTerm, llm, toolContract, scope,
                null);
    }

    public AgentPack {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(modelRole, "modelRole");
        Objects.requireNonNull(systemPrompt, "systemPrompt");
        if (systemPrompt.isBlank()) {
            throw new IllegalArgumentException("Agent pack " + id + " needs a system prompt");
        }
        if (scope != null && scope.isBlank()) {
            throw new IllegalArgumentException("Agent pack " + id + " has a blank scope");
        }
        scope = scope == null ? null : scope.strip();
        human = human == null ? HumanRules.none() : human;
        llm = llm == null ? LlmOptions.none() : llm;
        skills = skills == null ? List.of() : List.copyOf(skills);
        tools = tools == null ? List.of() : List.copyOf(tools);
        reads = reads == null ? List.of() : List.copyOf(reads);
        writeMemories = writeMemories == null ? List.of() : List.copyOf(writeMemories);
        toolContract = (toolContract == null ? ToolContract.none() : toolContract).checkedAgainst(tools);
        requireDistinct(id, "skill", skills.stream().map(Skill::id).toList());
        requireDistinct(id, "tool", tools);
        requireDistinct(id, "read memory", reads.stream().map(MemoryRead::slice).toList());
        requireDistinct(id, "write memory", writeMemories);
    }

    /**
     * The system prompt, then each skill under its {@code ## Skill: <title>} heading, in pack
     * order.
     */
    public String composedSystemPrompt() {
        if (this.skills.isEmpty()) {
            return this.systemPrompt;
        }
        StringBuilder composed = new StringBuilder(this.systemPrompt);
        for (Skill skill : this.skills) {
            composed.append("\n\n## Skill: ").append(skill.title()).append('\n').append(skill.body());
        }
        return composed.toString();
    }

    private static void requireDistinct(AgentId agentId, String kind, List<?> values) {
        if (new HashSet<>(values).size() != values.size()) {
            throw new IllegalArgumentException("Agent pack " + agentId + " lists a " + kind + " more than once");
        }
    }
}
