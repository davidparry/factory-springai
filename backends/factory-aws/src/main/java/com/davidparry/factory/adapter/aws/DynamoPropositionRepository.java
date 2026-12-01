package com.davidparry.factory.adapter.aws;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.memory.ContextId;

/**
 * DynamoDB propositions, partitioned by context and keyed by an id from an atomic counter. An
 * {@code ACTIVE#} marker per subject is written in the same transaction as the proposition, so a
 * context holds one active proposition per subject; the marker's key is a hash of the subject,
 * which may be longer than a sort key allows. A global secondary index from id to context serves
 * {@link #findById} and {@link #touchAccessed}, and DynamoDB fills it moments after a save. Only
 * the context is narrowed in DynamoDB; the rest of a query stays in {@link PropositionQuery#select}.
 */
public final class DynamoPropositionRepository implements PropositionRepository {

    private static final String PROPOSITION = "P#";

    private static final String ACTIVE = "ACTIVE#";

    /** How often an update that raced another one on the same proposition starts over. */
    private static final int ATTEMPTS = 10;

    private final DynamoMemoryTables tables;

    public DynamoPropositionRepository(DynamoMemoryTables tables) {
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public Proposition save(Proposition proposition) {
        Objects.requireNonNull(proposition, "proposition");
        try {
            return proposition.id() == null ? insert(proposition.withId(UUID.randomUUID())) : update(proposition);
        }
        catch (SdkException ex) {
            throw written(proposition, ex);
        }
    }

    @Override
    public Optional<Proposition> findById(UUID id) {
        try {
            Map<String, AttributeValue> home = locate(id);
            if (home == null) {
                return Optional.empty();
            }
            return Optional.ofNullable(this.tables.get(this.tables.propositions(), key(home)))
                    .map(DynamoPropositionRepository::proposition);
        }
        catch (SdkException ex) {
            throw new IllegalStateException("Proposition %s could not be read".formatted(id), ex);
        }
    }

    @Override
    public List<Proposition> query(PropositionQuery query, Instant now) {
        Objects.requireNonNull(query, "query");
        return query.select(inContext(query.contextId()), now);
    }

    @Override
    public List<Proposition> findBySubject(ContextId context, String subject) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(subject, "subject");
        return inContext(context).stream().filter(proposition -> proposition.subject().equals(subject)).toList();
    }

    @Override
    public void touchAccessed(Collection<UUID> ids, Instant now) {
        Objects.requireNonNull(ids, "ids");
        Objects.requireNonNull(now, "now");
        try {
            for (UUID id : ids.stream().filter(Objects::nonNull).distinct().toList()) {
                Map<String, AttributeValue> home = locate(id);
                if (home != null) {
                    touch(key(home), now);
                }
            }
        }
        catch (SdkException ex) {
            throw new IllegalStateException("Proposition access times could not be written", ex);
        }
    }

    private Proposition insert(Proposition saved) {
        List<TransactWriteItem> writes = new ArrayList<>();
        writes.add(put(item(saved, 1), "attribute_not_exists(#sk)", Map.of()));
        if (saved.status() == PropositionStatus.ACTIVE) {
            writes.add(put(marker(saved), "attribute_not_exists(#sk)", Map.of()));
        }
        try {
            this.tables.transact(writes, what(saved));
            return saved;
        }
        catch (TransactionCanceledException ex) {
            if (writes.size() > 1 && DynamoMemoryTables.conditionFailed(ex, 1)) {
                throw activeTaken(saved);
            }
            throw written(saved, ex);
        }
    }

    /** Replaces the stored version it read, moving the subject's marker along with it. */
    private Proposition update(Proposition proposition) {
        for (int attempt = 1;; attempt++) {
            Map<String, AttributeValue> stored = this.tables.get(this.tables.propositions(), key(proposition));
            if (stored == null) {
                throw new IllegalStateException("Proposition %s is not stored".formatted(proposition.id()));
            }
            Proposition old = proposition(stored);
            long version = Long.parseLong(stored.get("version").n());
            boolean wasActive = old.status() == PropositionStatus.ACTIVE;
            boolean isActive = proposition.status() == PropositionStatus.ACTIVE;
            boolean sameSubject = old.subject().equals(proposition.subject());
            List<TransactWriteItem> writes = new ArrayList<>();
            writes.add(put(item(proposition, version + 1), "#version = :version",
                    Map.of(":version", number(version))));
            if (wasActive && !(isActive && sameSubject)) {
                writes.add(removeMarker(old));
            }
            int claim = -1;
            if (isActive && !(wasActive && sameSubject)) {
                claim = writes.size();
                writes.add(put(marker(proposition), "attribute_not_exists(#sk) OR #holder = :id",
                        Map.of(":id", AttributeValue.fromS(proposition.id().toString()))));
            }
            try {
                this.tables.transact(writes, what(proposition));
                return proposition;
            }
            catch (TransactionCanceledException ex) {
                if (claim >= 0 && DynamoMemoryTables.conditionFailed(ex, claim)) {
                    throw activeTaken(proposition);
                }
                if (attempt == ATTEMPTS) {
                    throw written(proposition, ex);
                }
                DynamoMemoryTables.pause(attempt);
            }
        }
    }

    private void touch(Map<String, AttributeValue> key, Instant now) {
        try {
            this.tables.dynamo().updateItem(request -> request.tableName(this.tables.propositions())
                    .key(key)
                    .updateExpression("SET #accessed = :at")
                    .conditionExpression("attribute_exists(#sk)")
                    .expressionAttributeNames(Map.of("#accessed", "lastAccessed", "#sk", "sk"))
                    .expressionAttributeValues(Map.of(":at", AttributeValue.fromS(now.toString()))));
        }
        catch (ConditionalCheckFailedException gone) {
            // Removed since the index named it; there is nothing to touch.
        }
    }

    /** The context and sort key of the proposition with this id, from the index; null if it has none. */
    private Map<String, AttributeValue> locate(UUID id) {
        if (id == null) {
            return null;
        }
        List<Map<String, AttributeValue>> found = this.tables.dynamo()
                .query(request -> request.tableName(this.tables.propositions())
                        .indexName(DynamoMemoryTables.BY_ID)
                        .keyConditionExpression("#id = :id")
                        .expressionAttributeNames(Map.of("#id", "id"))
                        .expressionAttributeValues(Map.of(":id", AttributeValue.fromS(id.toString()))))
                .items();
        return found.isEmpty() ? null : found.getFirst();
    }

    private List<Proposition> inContext(ContextId context) {
        try {
            return this.tables.query(this.tables.propositions(), "context", context.value(), PROPOSITION)
                    .stream()
                    .map(DynamoPropositionRepository::proposition)
                    .sorted(Comparator.comparing(Proposition::created))
                    .toList();
        }
        catch (SdkException ex) {
            throw new IllegalStateException("Propositions in context '%s' could not be read".formatted(context), ex);
        }
    }

    private TransactWriteItem put(Map<String, AttributeValue> item, String condition,
            Map<String, AttributeValue> values) {
        return TransactWriteItem.builder()
                .put(put -> {
                    put.tableName(this.tables.propositions())
                            .item(item)
                            .conditionExpression(condition)
                            .expressionAttributeNames(names(condition));
                    if (!values.isEmpty()) {
                        put.expressionAttributeValues(values);
                    }
                })
                .build();
    }

    private TransactWriteItem removeMarker(Proposition old) {
        return TransactWriteItem.builder()
                .delete(delete -> delete.tableName(this.tables.propositions())
                        .key(Map.of("context", AttributeValue.fromS(old.context().value()), "sk",
                                AttributeValue.fromS(ACTIVE + subjectKey(old.subject()))))
                        .conditionExpression("attribute_not_exists(#sk) OR #holder = :id")
                        .expressionAttributeNames(Map.of("#sk", "sk", "#holder", "holder"))
                        .expressionAttributeValues(Map.of(":id", AttributeValue.fromS(old.id().toString()))))
                .build();
    }

    /** The names an expression uses, and only those, as DynamoDB refuses unused ones. */
    private static Map<String, String> names(String expression) {
        Map<String, String> names = new LinkedHashMap<>();
        for (String name : List.of("sk", "version", "holder")) {
            if (expression.contains("#" + name)) {
                names.put("#" + name, name);
            }
        }
        return names;
    }

    private static Map<String, AttributeValue> item(Proposition proposition, long version) {
        Map<String, AttributeValue> item = DynamoItems.item(MemoryDocuments.proposition(proposition));
        item.put("sk", AttributeValue.fromS(PROPOSITION + proposition.id()));
        item.put("version", number(version));
        return item;
    }

    private static Map<String, AttributeValue> marker(Proposition proposition) {
        return Map.of("context", AttributeValue.fromS(proposition.context().value()), "sk",
                AttributeValue.fromS(ACTIVE + subjectKey(proposition.subject())), "holder",
                AttributeValue.fromS(proposition.id().toString()));
    }

    private static Proposition proposition(Map<String, AttributeValue> item) {
        return MemoryDocuments.proposition(DynamoItems.fields(item));
    }

    private static Map<String, AttributeValue> key(Proposition proposition) {
        return Map.of("context", AttributeValue.fromS(proposition.context().value()), "sk",
                AttributeValue.fromS(PROPOSITION + proposition.id()));
    }

    private static Map<String, AttributeValue> key(Map<String, AttributeValue> home) {
        return Map.of("context", home.get("context"), "sk", home.get("sk"));
    }

    private static String subjectKey(String subject) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(subject.getBytes(StandardCharsets.UTF_8)));
        }
        catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is missing from this JVM", ex);
        }
    }

    private static String what(Proposition proposition) {
        return "A proposition in context '%s'".formatted(proposition.context());
    }

    private static IllegalStateException activeTaken(Proposition proposition) {
        return new IllegalStateException(
                "Context '%s' already holds an active proposition on that subject".formatted(proposition.context()));
    }

    private static IllegalStateException written(Proposition proposition, RuntimeException ex) {
        return new IllegalStateException(
                "Proposition in context '%s' could not be written".formatted(proposition.context()), ex);
    }

    private static AttributeValue number(long value) {
        return AttributeValue.fromN(Long.toString(value));
    }
}
