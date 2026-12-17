package com.davidparry.factory.domain.agent;

import java.util.Set;

/**
 * Which agents' prompts hold what their packs' staged blocks offer: the agents named in
 * {@code factory.memory.v2.compose.agents}. Every other agent's call still asks a staged block's
 * source, and its manifest names each memory the block offered as
 * {@link OmissionReason#SHADOW}, so the pack an agent would get is on record before its prompt
 * changes, and taking an agent off the list gives it back the prompt it had.
 */
public record MemoryRollout(Set<AgentId> agents) {

    public MemoryRollout {
        agents = Set.copyOf(agents);
    }

    /** No agent's prompt holds staged memory. */
    public static MemoryRollout none() {
        return new MemoryRollout(Set.of());
    }

    /** Whether {@code agent}'s prompts hold what its pack's staged blocks offer. */
    public boolean live(AgentId agent) {
        return this.agents.contains(agent);
    }
}
