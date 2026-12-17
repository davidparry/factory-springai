package com.davidparry.factory.adapter.aws;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeQuery;
import com.davidparry.factory.domain.episodic.EpisodeRepository;

/**
 * DynamoDB episodes, partitioned by what one query reads. An episode's item sorts by its recency key,
 * so a query reads the newest first. An {@code ID#} item, written in the same transaction on the
 * condition that it is new, keeps each id once, since a second recording of an episode may carry
 * another end and so another sort key.
 */
public final class DynamoEpisodeRepository implements EpisodeRepository {

    private static final String EPISODE = "E#";

    private static final String ID = "ID#";

    private final DynamoMemoryTables tables;

    public DynamoEpisodeRepository(DynamoMemoryTables tables) {
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public boolean record(Episode episode) {
        Objects.requireNonNull(episode, "episode");
        Map<String, Object> fields = MemoryDocuments.episode(episode);
        Map<String, AttributeValue> item = DynamoItems.item(fields);
        item.put("sk", AttributeValue.fromS(EPISODE + fields.get("recencyKey")));
        Map<String, AttributeValue> guard = Map.of("partition", item.get("partition"), "sk",
                AttributeValue.fromS(ID + episode.id()));
        String what = "The episode of step '%s' of work '%s'".formatted(episode.step().value(),
                episode.work().value());
        try {
            this.tables.transact(List.of(put(guard), put(item)), what);
            return true;
        }
        catch (TransactionCanceledException ex) {
            if (DynamoMemoryTables.conditionFailed(ex, 0)) {
                return false;
            }
            throw new IllegalStateException(what + " could not be written", ex);
        }
        catch (SdkException ex) {
            throw new IllegalStateException(what + " could not be written", ex);
        }
    }

    @Override
    public List<Episode> query(EpisodeQuery query) {
        Objects.requireNonNull(query, "query");
        try {
            return this.tables.dynamo()
                    .queryPaginator(request -> request.tableName(this.tables.episodes())
                            .consistentRead(true)
                            .keyConditionExpression("#pk = :pk AND begins_with(#sk, :prefix)")
                            .expressionAttributeNames(Map.of("#pk", "partition", "#sk", "sk"))
                            .expressionAttributeValues(Map.of(":pk",
                                    AttributeValue.fromS(MemoryDocuments.episodePartition(query)), ":prefix",
                                    AttributeValue.fromS(EPISODE)))
                            .limit(query.limit()))
                    .items()
                    .stream()
                    .limit(query.limit())
                    .map(item -> MemoryDocuments.episode(DynamoItems.fields(item)))
                    .toList();
        }
        catch (SdkException ex) {
            throw new IllegalStateException(
                    "The episodes of agent '%s' could not be read".formatted(query.agent().value()), ex);
        }
    }

    private TransactWriteItem put(Map<String, AttributeValue> item) {
        return TransactWriteItem.builder()
                .put(put -> put.tableName(this.tables.episodes())
                        .item(item)
                        .conditionExpression("attribute_not_exists(#sk)")
                        .expressionAttributeNames(Map.of("#sk", "sk")))
                .build();
    }
}
