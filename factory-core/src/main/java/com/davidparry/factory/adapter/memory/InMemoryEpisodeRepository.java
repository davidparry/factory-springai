package com.davidparry.factory.adapter.memory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeQuery;
import com.davidparry.factory.domain.episodic.EpisodeRepository;

/** Episodes in this JVM's memory, by id; they do not survive a restart. */
public final class InMemoryEpisodeRepository implements EpisodeRepository {

    private final Map<String, Episode> episodes = new LinkedHashMap<>();

    @Override
    public synchronized boolean record(Episode episode) {
        Objects.requireNonNull(episode, "episode");
        return this.episodes.putIfAbsent(episode.id(), episode) == null;
    }

    @Override
    public synchronized List<Episode> query(EpisodeQuery query) {
        Objects.requireNonNull(query, "query");
        return this.episodes.values().stream().filter(query::matches).sorted(Episode.NEWEST_FIRST)
                .limit(query.limit()).toList();
    }
}
