package com.davidparry.factory.domain.agent;

/**
 * A pack's {@code episodes} block: the agent may be shown what earlier steps like its own did and
 * how they ended, at most {@code limit} of them. A pack without the block is shown none.
 *
 * @param staged whether only the prompts of agents named in {@code factory.memory.v2.compose.agents}
 *        hold them; every other agent's manifest names them as shadow
 */
public record EpisodesReference(int limit, boolean staged) {

    /** How many episodes a block that sets no limit allows. */
    public static final int DEFAULT_LIMIT = 3;

    public EpisodesReference {
        if (limit < 1) {
            throw new IllegalArgumentException("An episodes limit is at least 1, not " + limit);
        }
    }

    /** A block every agent's prompt reads as soon as its pack declares it. */
    public EpisodesReference(int limit) {
        this(limit, false);
    }
}
