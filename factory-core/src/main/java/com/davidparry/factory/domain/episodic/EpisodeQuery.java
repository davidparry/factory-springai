package com.davidparry.factory.domain.episodic;

import java.util.Objects;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.memory.MemoryScope;

/**
 * Which episodes to read: one partition, the episodes of {@code agent} under {@code contractVersion}
 * in {@code scope}'s tenant, factory and project, whatever repository each run read; at most
 * {@code limit} of them, newest first. Episodes of another project are never reused.
 */
public record EpisodeQuery(MemoryScope scope, AgentId agent, int contractVersion, int limit) {

    public EpisodeQuery {
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(agent, "agent");
        if (contractVersion < 1) {
            throw new IllegalArgumentException("A contract version starts at 1, not " + contractVersion);
        }
        if (limit < 1) {
            throw new IllegalArgumentException("A query reads at least one episode, not " + limit);
        }
    }

    /** Whether {@code episode} is in the query's partition. */
    public boolean matches(Episode episode) {
        return episode.scope().sharesProject(this.scope) && episode.agent().equals(this.agent)
                && episode.contractVersion() == this.contractVersion;
    }
}
