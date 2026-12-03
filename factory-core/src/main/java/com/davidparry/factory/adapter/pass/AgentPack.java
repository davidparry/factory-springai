package com.davidparry.factory.adapter.pass;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.agent.ModelRole;

/**
 * What one {@code agents/<pack>/agent.md} says of its agent beyond the prompt, which is the
 * Jinja template {@code prompts/<id>.jinja}: the model category it runs on, the text it reads for
 * the input screen, its tools, what it reads from long-term memory and the rules that hold a run for
 * a person.
 *
 * @param scope the kind of text the agent reads, for the screen's off-task question; blank when none
 * @param tools the tool groups it may call, {@code board} or an MCP server's tool names
 * @param toolMinimums the calls a reply needs of each tool before it is trusted
 * @param longTerm what it reads from long-term memory, or {@code null} when it reads none
 * @param directory the pack's directory on the classpath, such as {@code agents/readiness/}
 */
public record AgentPack(AgentId id, ModelRole role, String scope, List<String> tools,
        Map<String, Integer> toolMinimums, LongTermReference longTerm, HumanRules human, String directory) {

    public AgentPack {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(role, "role");
        scope = scope == null ? "" : scope.strip();
        tools = tools == null ? List.of() : List.copyOf(tools);
        toolMinimums = toolMinimums == null ? Map.of() : Map.copyOf(toolMinimums);
        human = human == null ? HumanRules.none() : human;
        Objects.requireNonNull(directory, "directory");
    }

    /** The Jinja template the agent's prompt is rendered from, under {@code prompts/}. */
    public String template() {
        return this.id.value();
    }

    /** What it reads from long-term memory, when its pack has a {@code long-term} block. */
    public Optional<LongTermReference> memory() {
        return Optional.ofNullable(this.longTerm);
    }
}
