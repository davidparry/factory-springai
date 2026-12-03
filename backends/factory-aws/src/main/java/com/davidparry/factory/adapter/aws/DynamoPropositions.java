package com.davidparry.factory.adapter.aws;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;

import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.dice.proposition.Proposition;

import com.davidparry.factory.adapter.longterm.PropositionCodec;
import com.davidparry.factory.adapter.longterm.StoredPropositionRepository;

/**
 * DynamoDB propositions: each DICE proposition is an item in its context's partition, holding the
 * proposition as JSON and the Base64 of its embedding, and an index item in its own partition names
 * that context. Both are written in one transaction, and every read is consistent.
 */
public final class DynamoPropositions extends StoredPropositionRepository {

    private static final String CONTEXT = "context#";

    private static final String PROPOSITION = "P#";

    private static final String INDEX = "proposition#";

    private static final String FILED = "context";

    private static final String CONTEXT_ID = "contextId";

    private static final String DOCUMENT = "document";

    private static final String EMBEDDING = "embedding";

    private final DynamoMemoryTables tables;

    public DynamoPropositions(DynamoMemoryTables tables, EmbeddingService embeddings) {
        super(embeddings);
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    protected void put(Proposition proposition, float[] embedding) {
        String id = proposition.getId();
        String context = proposition.getContextIdValue();
        Map<String, AttributeValue> item = new LinkedHashMap<>(DynamoMemoryTables.key(CONTEXT + context, PROPOSITION + id));
        item.put(DOCUMENT, AttributeValue.fromS(PropositionCodec.write(proposition)));
        String vector = PropositionCodec.vector(embedding);
        if (vector != null) {
            item.put(EMBEDDING, AttributeValue.fromS(vector));
        }
        Map<String, AttributeValue> index = new LinkedHashMap<>(DynamoMemoryTables.key(INDEX + id, FILED));
        index.put(CONTEXT_ID, AttributeValue.fromS(context));
        List<TransactWriteItem> writes = new ArrayList<>();
        writes.add(TransactWriteItem.builder().put(put -> put.tableName(table()).item(item)).build());
        writes.add(TransactWriteItem.builder().put(put -> put.tableName(table()).item(index)).build());
        filed(id).filter(previous -> !previous.equals(context))
            .ifPresent(previous -> writes.add(TransactWriteItem.builder()
                .delete(delete -> delete.tableName(table())
                    .key(DynamoMemoryTables.key(CONTEXT + previous, PROPOSITION + id)))
                .build()));
        this.tables.transact(writes, "Proposition " + id);
    }

    @Override
    protected Optional<Stored> get(String id) {
        return filed(id).flatMap(context -> {
            GetItemResponse response = this.tables.dynamo().getItem(request -> request.tableName(table())
                .key(DynamoMemoryTables.key(CONTEXT + context, PROPOSITION + id))
                .consistentRead(true));
            return response.hasItem() ? Optional.of(stored(response.item())) : Optional.empty();
        });
    }

    @Override
    protected List<Stored> all() {
        List<Stored> all = new ArrayList<>();
        this.tables.dynamo().scanPaginator(request -> request.tableName(table()).consistentRead(true))
            .items()
            .forEach(item -> {
                if (item.get(DynamoMemoryTables.SORT).s().startsWith(PROPOSITION)) {
                    all.add(stored(item));
                }
            });
        return all;
    }

    @Override
    protected List<Stored> inContext(String context) {
        return this.tables.query(table(), CONTEXT + context, PROPOSITION).stream()
            .map(DynamoPropositions::stored)
            .toList();
    }

    @Override
    protected boolean remove(String id) {
        Optional<String> context = filed(id);
        context.ifPresent(filed -> this.tables.deleteAll(table(), List.of(
                DynamoMemoryTables.key(CONTEXT + filed, PROPOSITION + id), DynamoMemoryTables.key(INDEX + id, FILED))));
        return context.isPresent();
    }

    @Override
    protected int size() {
        int[] count = { 0 };
        this.tables.dynamo().scanPaginator(request -> request.tableName(table()).consistentRead(true))
            .items()
            .forEach(item -> {
                if (FILED.equals(item.get(DynamoMemoryTables.SORT).s())) {
                    count[0]++;
                }
            });
        return count[0];
    }

    /** The context the proposition {@code id} is filed under, when there is one. */
    private Optional<String> filed(String id) {
        GetItemResponse response = this.tables.dynamo().getItem(request -> request.tableName(table())
            .key(DynamoMemoryTables.key(INDEX + id, FILED))
            .consistentRead(true));
        return response.hasItem() ? Optional.of(response.item().get(CONTEXT_ID).s()) : Optional.empty();
    }

    private String table() {
        return this.tables.propositions();
    }

    private static Stored stored(Map<String, AttributeValue> item) {
        AttributeValue embedding = item.get(EMBEDDING);
        return new Stored(PropositionCodec.read(item.get(DOCUMENT).s()),
                PropositionCodec.vector(embedding == null ? null : embedding.s()));
    }
}
