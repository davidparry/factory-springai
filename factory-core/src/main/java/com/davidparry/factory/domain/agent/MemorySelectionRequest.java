package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Objects;

/**
 * What the memory selector is shown: whose prompt it is choosing for, that agent's task, how many
 * tokens the choice may use, and one line per candidate. Never the candidates' full text: the
 * selection call has to stay small next to the call it is choosing for.
 */
public record MemorySelectionRequest(AgentId agent, String task, List<ContextCandidate> candidates, int room) {

    /** Characters of the task shown to the selector. */
    static final int TASK_LIMIT = 4000;

    public MemorySelectionRequest {
        Objects.requireNonNull(agent, "agent");
        Objects.requireNonNull(task, "task");
        candidates = List.copyOf(candidates);
    }

    /** The selector's user message. */
    public String render() {
        String shown = this.task.length() <= TASK_LIMIT ? this.task
                : this.task.substring(0, TASK_LIMIT) + "\n[task cut to its first " + TASK_LIMIT + " characters]";
        StringBuilder text = new StringBuilder()
                .append("Agent: ").append(this.agent.value()).append('\n')
                .append("Room: ").append(this.room).append(" tokens\n\n")
                .append("Task:\n").append(shown).append("\n\n")
                .append("Candidates (id | section | tokens | first line):\n");
        for (ContextCandidate candidate : this.candidates) {
            text.append("- ").append(candidate.id())
                    .append(" | ").append(candidate.section())
                    .append(" | ").append(candidate.tokens())
                    .append(" | ").append(candidate.summary())
                    .append('\n');
        }
        return text.toString();
    }
}
