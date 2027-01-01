package com.davidparry.factory.domain.agent;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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
 * @param contract the contract version and the checks the pack requires; version 1 requiring none
 *        when the pack says nothing
 * @param episodes how many earlier steps like this one the agent may be shown, or {@code null} for none
 * @param profile the profile the pack is composed with; empty for none
 * @param mcpTools MCP tools from a server other than the factory's own that this pack lists; empty
 *        when the pack names none
 * @param autoApprove whether this pack accepts a critical security proposal without a person; true
 *        when the pack omits {@code auto-approve}
 */
public record AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools,
        List<MemoryRead> reads, List<MemoryId> writeMemories, LongTermReference longTerm, LlmOptions llm,
        ToolContract toolContract, String scope, HumanRules human, AgentContract contract, EpisodesReference episodes,
        CompiledProfile profile, List<String> mcpTools, boolean autoApprove) {

    /** A pack without long-term memory, model settings, a tool contract or a scope. */
    public AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools,
            List<MemoryRead> reads, List<MemoryId> writeMemories) {
        this(id, modelRole, systemPrompt, skills, tools, reads, writeMemories, null, null, null, null, null, null, null,
                null, null);
    }

    /** A pack without a tool contract or a scope. */
    public AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools,
            List<MemoryRead> reads, List<MemoryId> writeMemories, LongTermReference longTerm, LlmOptions llm) {
        this(id, modelRole, systemPrompt, skills, tools, reads, writeMemories, longTerm, llm, null, null, null, null,
                null, null, null);
    }

    /** A pack without {@code human} rules, a contract, episodes or a profile. */
    public AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools,
            List<MemoryRead> reads, List<MemoryId> writeMemories, LongTermReference longTerm, LlmOptions llm,
            ToolContract toolContract, String scope) {
        this(id, modelRole, systemPrompt, skills, tools, reads, writeMemories, longTerm, llm, toolContract, scope,
                null, null, null, null, null);
    }

    /** A pack without {@code mcp-tools}. */
    public AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools,
            List<MemoryRead> reads, List<MemoryId> writeMemories, LongTermReference longTerm, LlmOptions llm,
            ToolContract toolContract, String scope, HumanRules human, AgentContract contract,
            EpisodesReference episodes, CompiledProfile profile) {
        this(id, modelRole, systemPrompt, skills, tools, reads, writeMemories, longTerm, llm, toolContract, scope,
                human, contract, episodes, profile, null);
    }

    /** A pack that auto-approves a critical security proposal. */
    public AgentPack(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools,
            List<MemoryRead> reads, List<MemoryId> writeMemories, LongTermReference longTerm, LlmOptions llm,
            ToolContract toolContract, String scope, HumanRules human, AgentContract contract,
            EpisodesReference episodes, CompiledProfile profile, List<String> mcpTools) {
        this(id, modelRole, systemPrompt, skills, tools, reads, writeMemories, longTerm, llm, toolContract, scope,
                human, contract, episodes, profile, mcpTools, true);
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
        contract = contract == null ? AgentContract.defaults() : contract;
        profile = profile == null ? CompiledProfile.empty() : profile;
        skills = skills == null ? List.of() : List.copyOf(skills);
        tools = tools == null ? List.of() : List.copyOf(tools);
        reads = reads == null ? List.of() : List.copyOf(reads);
        writeMemories = writeMemories == null ? List.of() : List.copyOf(writeMemories);
        mcpTools = mcpTools == null ? List.of() : List.copyOf(mcpTools);
        toolContract = (toolContract == null ? ToolContract.none() : toolContract).checkedAgainst(tools);
        requireDistinct(id, "skill", skills.stream().map(Skill::id).toList());
        requireDistinct(id, "tool", tools);
        requireDistinct(id, "mcp tool", mcpTools);
        requireDistinct(id, "read memory", reads.stream().map(MemoryRead::slice).toList());
        requireDistinct(id, "write memory", writeMemories);
    }

    /**
     * The system prompt, then each skill under its {@code ## Skill: <title>} heading, in pack
     * order, then the profile's instructions for this agent, when it has any.
     */
    public String composedSystemPrompt() {
        return SystemPrompts.compose(this.systemPrompt, this.skills, this.profile.instructionsFor(this.id));
    }

    /**
     * The checks that must be bound to the agent before the factory starts: the contract's, then
     * those the profile's rules for this agent name.
     */
    public List<CheckId> requiredChecks() {
        Set<CheckId> required = new LinkedHashSet<>(this.contract.requiredChecks());
        required.addAll(this.profile.checksFor(this.id));
        return List.copyOf(required);
    }

    /**
     * The {@link #requiredChecks()} that nothing enforces when the agent's output passes
     * {@code guard}: neither the guard nor, when the pack has them, its tool contract or its
     * {@code human} rules.
     */
    public List<CheckId> unboundChecks(OutputGuard<?> guard) {
        Set<CheckId> bound = new HashSet<>(guard.checks());
        if (!this.toolContract.isEmpty()) {
            bound.add(ToolContract.CHECK);
        }
        if (!this.human.isEmpty()) {
            bound.add(HumanRules.CHECK);
        }
        return requiredChecks().stream().filter(check -> !bound.contains(check)).toList();
    }

    private static void requireDistinct(AgentId agentId, String kind, List<?> values) {
        if (new HashSet<>(values).size() != values.size()) {
            throw new IllegalArgumentException("Agent pack " + agentId + " lists a " + kind + " more than once");
        }
    }
}
