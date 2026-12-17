package com.davidparry.factory.adapter.mongodb;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bson.Document;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeQuery;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Sorts;

import static com.mongodb.client.model.Filters.eq;

/**
 * MongoDB episodes, one document each keyed by the episode's id, so recording one again inserts
 * nothing. A query reads one partition, newest first, through the index on its partition and
 * recency key.
 */
public final class MongoEpisodeRepository implements EpisodeRepository {

    private final MongoCollection<Document> episodes;

    public MongoEpisodeRepository(MongoMemoryCollections mongo) {
        Objects.requireNonNull(mongo, "mongo");
        this.episodes = mongo.collection(MongoMemoryCollections.EPISODES);
    }

    @Override
    public boolean record(Episode episode) {
        Objects.requireNonNull(episode, "episode");
        Map<String, Object> fields = MemoryDocuments.episode(episode);
        fields.put("_id", fields.remove("id"));
        try {
            this.episodes.insertOne(new Document(fields));
            return true;
        }
        catch (MongoException ex) {
            if (MongoMemoryCollections.duplicateKey(ex)) {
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
            List<Episode> found = new ArrayList<>();
            for (Document document : this.episodes.find(eq("partition", MemoryDocuments.episodePartition(query)))
                    .sort(Sorts.ascending("recencyKey"))
                    .limit(query.limit())) {
                found.add(MemoryDocuments.episode(document));
            }
            return found;
        }
        catch (MongoException ex) {
            throw new IllegalStateException(
                    "The episodes of agent '%s' could not be read".formatted(query.agent().value()), ex);
        }
    }
}
