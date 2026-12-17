package com.davidparry.factory.domain.episodic;

import java.util.List;

/**
 * Where episodes are kept, chosen by {@code factory.memory.episodes.backend}. Every adapter runs
 * {@code EpisodeRepositoryContract}.
 */
public interface EpisodeRepository {

    /**
     * Keeps {@code episode} unless one with its {@link Episode#id()} is kept already, which stays as it
     * was, so a memory job done twice records each episode once.
     *
     * @return whether it was new
     */
    boolean record(Episode episode);

    /** The query's partition, at most its limit, in {@link Episode#NEWEST_FIRST} order. */
    List<Episode> query(EpisodeQuery query);
}
