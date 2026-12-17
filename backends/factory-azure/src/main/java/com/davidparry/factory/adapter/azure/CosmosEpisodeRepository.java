package com.davidparry.factory.adapter.azure;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.azure.cosmos.CosmosException;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.models.SqlParameter;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeQuery;
import com.davidparry.factory.domain.episodic.EpisodeRepository;

/**
 * Cosmos DB episodes, partitioned by what one query reads and named by the episode's id, so recording
 * one again creates nothing. A query reads one partition in recency key order: newest first.
 */
public final class CosmosEpisodeRepository implements EpisodeRepository {

    private final CosmosMemoryContainers containers;

    public CosmosEpisodeRepository(CosmosMemoryContainers containers) {
        this.containers = Objects.requireNonNull(containers, "containers");
    }

    @Override
    public boolean record(Episode episode) {
        Objects.requireNonNull(episode, "episode");
        Map<String, Object> document = MemoryDocuments.episode(episode);
        try {
            this.containers.episodes().createItem(document, new PartitionKey((String) document.get("partition")),
                    new CosmosItemRequestOptions());
            return true;
        }
        catch (CosmosException ex) {
            if (ex.getStatusCode() == CosmosMemoryContainers.CONFLICT) {
                return false;
            }
            throw new IllegalStateException("The episode of step '%s' of work '%s' could not be written"
                    .formatted(episode.step().value(), episode.work().value()), ex);
        }
    }

    @Override
    public List<Episode> query(EpisodeQuery query) {
        Objects.requireNonNull(query, "query");
        try {
            return this.containers
                    .query(this.containers.episodes(), MemoryDocuments.episodePartition(query),
                            CosmosMemoryContainers.DOCUMENT, "SELECT TOP @limit * FROM c ORDER BY c.recencyKey",
                            new SqlParameter("@limit", query.limit()))
                    .stream()
                    .map(MemoryDocuments::episode)
                    .toList();
        }
        catch (CosmosException ex) {
            throw new IllegalStateException(
                    "The episodes of agent '%s' could not be read".formatted(query.agent().value()), ex);
        }
    }
}
