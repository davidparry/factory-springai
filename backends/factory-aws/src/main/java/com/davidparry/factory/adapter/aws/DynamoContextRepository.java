package com.davidparry.factory.adapter.aws;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.KeysAndAttributes;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryContext;

/**
 * DynamoDB contexts: one partition per context, holding a {@code META} item and the entries and
 * bindings of the context's current generation. {@code META} names that generation and the next
 * entry position, and readers see only what it names.
 * <p>
 * A save writes a whole new generation that no reader looks at yet, then points {@code META} at
 * it in one write, so readers see the old context or the new one and a save has no size limit
 * beyond DynamoDB's 400 KB per entry; the last of two concurrent saves wins. {@link #addEntries}
 * is one transaction that moves the next position only from where it read it, so concurrent
 * additions retry instead of racing for positions; it takes at most 99 new entries at once.
 * Entries are keyed by content, so a second copy is refused natively. Nothing is dropped to a
 * window size.
 */
public final class DynamoContextRepository implements ContextRepository {

    private static final Logger log = LoggerFactory.getLogger(DynamoContextRepository.class);

    private static final String META = "META";

    /** How often an addition or read that raced another writer starts over. */
    private static final int ATTEMPTS = 50;

    private static final int BATCH_GET = 100;

    private final DynamoMemoryTables tables;

    public DynamoContextRepository(DynamoMemoryTables tables) {
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public MemoryContext create() {
        return createWithId(new ContextId(UUID.randomUUID().toString()));
    }

    @Override
    public MemoryContext createWithId(ContextId id) {
        Objects.requireNonNull(id, "id");
        try {
            this.tables.dynamo().putItem(request -> request.tableName(this.tables.contexts())
                    .item(meta(id, newGeneration(), 0))
                    .conditionExpression("attribute_not_exists(#sk)")
                    .expressionAttributeNames(Map.of("#sk", "sk")));
        }
        catch (ConditionalCheckFailedException ex) {
            throw new IllegalStateException("A memory context with id " + id + " already exists");
        }
        catch (SdkException ex) {
            throw failed("Memory context '%s' could not be written", id, ex);
        }
        return new MemoryContext(id);
    }

    @Override
    public MemoryContext save(MemoryContext context) {
        Objects.requireNonNull(context, "context");
        ContextId id = context.id();
        String generation = newGeneration();
        String what = "Memory context '%s'".formatted(id);
        List<Map<String, AttributeValue>> items = new ArrayList<>();
        int position = 0;
        for (ContextEntry entry : context.entries()) {
            items.add(entry(id, generation, position++, entry));
        }
        int bound = 0;
        for (Map.Entry<String, ContextEntry> binding : context.bindings().entrySet()) {
            items.add(binding(id, generation, bound++, binding.getKey(), binding.getValue()));
        }
        items.forEach(item -> DynamoMemoryTables.checked(item, what));
        try {
            this.tables.putAll(this.tables.contexts(), items);
        }
        catch (SdkException | IllegalStateException ex) {
            removeGeneration(id, generation);
            throw failed("Memory context '%s' could not be written", id, ex);
        }
        Map<String, AttributeValue> replaced;
        try {
            replaced = this.tables.dynamo()
                    .putItem(request -> request.tableName(this.tables.contexts())
                            .item(meta(id, generation, context.entries().size()))
                            .returnValues(ReturnValue.ALL_OLD))
                    .attributes();
        }
        catch (SdkException ex) {
            // META may name the new generation even so, so it stays.
            throw failed("Memory context '%s' could not be written", id, ex);
        }
        if (replaced.containsKey("generation")) {
            removeGeneration(id, replaced.get("generation").s());
        }
        return context;
    }

    @Override
    public int addEntries(ContextId id, List<ContextEntry> entries) {
        Objects.requireNonNull(id, "id");
        Map<String, ContextEntry> distinct = new LinkedHashMap<>();
        for (ContextEntry entry : entries) {
            distinct.putIfAbsent(MemoryDocuments.contentKey(entry), entry);
        }
        String what = "An addition to memory context '%s'".formatted(id);
        try {
            for (int attempt = 1;; attempt++) {
                Map<String, AttributeValue> meta = this.tables.get(this.tables.contexts(), key(id, META));
                String generation = meta == null ? newGeneration() : meta.get("generation").s();
                long next = meta == null ? 0 : Long.parseLong(meta.get("next").n());
                Set<String> held = meta == null ? Set.of() : held(id, generation, distinct.keySet());
                List<TransactWriteItem> writes = new ArrayList<>();
                long position = next;
                for (Map.Entry<String, ContextEntry> adding : distinct.entrySet()) {
                    if (!held.contains(adding.getKey())) {
                        Map<String, AttributeValue> item = entry(id, generation, position++, adding.getValue());
                        writes.add(TransactWriteItem.builder()
                                .put(put -> put.tableName(this.tables.contexts())
                                        .item(item)
                                        .conditionExpression("attribute_not_exists(#sk)")
                                        .expressionAttributeNames(Map.of("#sk", "sk")))
                                .build());
                    }
                }
                int added = writes.size();
                if (meta != null && added == 0) {
                    return 0;
                }
                writes.addFirst(meta == null ? createMeta(id, generation, position) : moveNext(id, generation, next, position));
                try {
                    this.tables.transact(writes, what);
                    return added;
                }
                catch (TransactionCanceledException ex) {
                    if (attempt == ATTEMPTS) {
                        throw failed("Memory context '%s' could not be written", id, ex);
                    }
                    DynamoMemoryTables.pause(Math.min(attempt, 4));
                }
            }
        }
        catch (SdkException ex) {
            throw failed("Memory context '%s' could not be written", id, ex);
        }
    }

    @Override
    public Optional<MemoryContext> findById(ContextId id) {
        Objects.requireNonNull(id, "id");
        try {
            for (int attempt = 1;; attempt++) {
                Map<String, AttributeValue> meta = this.tables.get(this.tables.contexts(), key(id, META));
                if (meta == null) {
                    return Optional.empty();
                }
                String generation = meta.get("generation").s();
                long next = Long.parseLong(meta.get("next").n());
                List<Map<String, AttributeValue>> items = this.tables.query(this.tables.contexts(), "context", id.value(),
                        "G#" + generation + "#");
                Map<String, AttributeValue> after = this.tables.get(this.tables.contexts(), key(id, META));
                if (after == null) {
                    return Optional.empty();
                }
                if (!generation.equals(after.get("generation").s()) && attempt < ATTEMPTS) {
                    continue;
                }
                return Optional.of(context(id, items, next));
            }
        }
        catch (SdkException ex) {
            throw failed("Memory context '%s' could not be read", id, ex);
        }
    }

    @Override
    public void delete(MemoryContext context) {
        Objects.requireNonNull(context, "context");
        ContextId id = context.id();
        try {
            Map<String, AttributeValue> deleted = this.tables.dynamo()
                    .deleteItem(request -> request.tableName(this.tables.contexts())
                            .key(key(id, META))
                            .returnValues(ReturnValue.ALL_OLD))
                    .attributes();
            if (deleted.containsKey("generation")) {
                removeGeneration(id, deleted.get("generation").s());
            }
        }
        catch (SdkException ex) {
            throw failed("Memory context '%s' could not be written", id, ex);
        }
    }

    /**
     * The context as {@code META} named it: entries a concurrent addition wrote past the position
     * read with it are left out, so the read is one moment's context.
     */
    private static MemoryContext context(ContextId id, List<Map<String, AttributeValue>> items, long next) {
        List<Map<String, AttributeValue>> entries = new ArrayList<>();
        List<Map<String, AttributeValue>> bindings = new ArrayList<>();
        for (Map<String, AttributeValue> item : items) {
            (item.containsKey("name") ? bindings : entries).add(item);
        }
        Comparator<Map<String, AttributeValue>> byPosition = Comparator
                .comparingLong(item -> Long.parseLong(item.get("position").n()));
        entries.sort(byPosition);
        bindings.sort(byPosition);
        MemoryContext context = new MemoryContext(id);
        for (Map<String, AttributeValue> entry : entries) {
            if (Long.parseLong(entry.get("position").n()) < next) {
                context.add(MemoryDocuments.contextEntry(DynamoItems.fields(entry)));
            }
        }
        for (Map<String, AttributeValue> binding : bindings) {
            context.bind(binding.get("name").s(), MemoryDocuments.contextEntry(DynamoItems.fields(binding)));
        }
        return context;
    }

    /** Which of the content keys the generation already holds. */
    private Set<String> held(ContextId id, String generation, Set<String> contentKeys) {
        List<Map<String, AttributeValue>> keys = contentKeys.stream()
                .map(contentKey -> key(id, entrySort(generation, contentKey)))
                .toList();
        Set<String> held = new HashSet<>();
        for (int from = 0; from < keys.size(); from += BATCH_GET) {
            Map<String, KeysAndAttributes> pending = Map.of(this.tables.contexts(), KeysAndAttributes.builder()
                    .keys(keys.subList(from, Math.min(from + BATCH_GET, keys.size())))
                    .consistentRead(true)
                    .projectionExpression("#ck")
                    .expressionAttributeNames(Map.of("#ck", "contentKey"))
                    .build());
            for (int attempt = 1; !pending.isEmpty(); attempt++) {
                if (attempt > 1) {
                    DynamoMemoryTables.pause(attempt);
                }
                Map<String, KeysAndAttributes> asking = pending;
                var response = this.tables.dynamo().batchGetItem(request -> request.requestItems(asking));
                response.responses().getOrDefault(this.tables.contexts(), List.of())
                        .forEach(item -> held.add(item.get("contentKey").s()));
                pending = response.unprocessedKeys();
            }
        }
        return held;
    }

    private TransactWriteItem createMeta(ContextId id, String generation, long next) {
        return TransactWriteItem.builder()
                .put(put -> put.tableName(this.tables.contexts())
                        .item(meta(id, generation, next))
                        .conditionExpression("attribute_not_exists(#sk)")
                        .expressionAttributeNames(Map.of("#sk", "sk")))
                .build();
    }

    /** Moves the next position, but only within the generation and from the position the writer read. */
    private TransactWriteItem moveNext(ContextId id, String generation, long from, long to) {
        return TransactWriteItem.builder()
                .update(update -> update.tableName(this.tables.contexts())
                        .key(key(id, META))
                        .updateExpression("SET #next = :to")
                        .conditionExpression("#generation = :generation AND #next = :from")
                        .expressionAttributeNames(Map.of("#next", "next", "#generation", "generation"))
                        .expressionAttributeValues(Map.of(":generation", AttributeValue.fromS(generation), ":from",
                                number(from), ":to", number(to))))
                .build();
    }

    /** Removes a generation nobody reads any more; one left behind only takes space. */
    private void removeGeneration(ContextId id, String generation) {
        try {
            List<Map<String, AttributeValue>> keys = this.tables
                    .query(this.tables.contexts(), "context", id.value(), "G#" + generation + "#")
                    .stream()
                    .map(item -> key(id, item.get("sk").s()))
                    .toList();
            this.tables.deleteAll(this.tables.contexts(), keys);
        }
        catch (SdkException | IllegalStateException ex) {
            log.warn("Unused entries of memory context '{}' could not be removed; nothing reads them", id, ex);
        }
    }

    private static Map<String, AttributeValue> meta(ContextId id, String generation, long next) {
        Map<String, AttributeValue> item = new LinkedHashMap<>(key(id, META));
        item.put("generation", AttributeValue.fromS(generation));
        item.put("next", number(next));
        return item;
    }

    private static Map<String, AttributeValue> entry(ContextId id, String generation, long position, ContextEntry entry) {
        String contentKey = MemoryDocuments.contentKey(entry);
        Map<String, AttributeValue> item = DynamoItems.item(MemoryDocuments.contextEntry(entry));
        item.putAll(key(id, entrySort(generation, contentKey)));
        item.put("contentKey", AttributeValue.fromS(contentKey));
        item.put("position", number(position));
        return item;
    }

    private static Map<String, AttributeValue> binding(ContextId id, String generation, long position, String name,
            ContextEntry entry) {
        Map<String, AttributeValue> item = DynamoItems.item(MemoryDocuments.contextEntry(entry));
        item.putAll(key(id, "G#%s#B#%010d".formatted(generation, position)));
        item.put("name", AttributeValue.fromS(name));
        item.put("position", number(position));
        return item;
    }

    private static String entrySort(String generation, String contentKey) {
        return "G#" + generation + "#E#" + contentKey;
    }

    private static Map<String, AttributeValue> key(ContextId id, String sort) {
        return Map.of("context", AttributeValue.fromS(id.value()), "sk", AttributeValue.fromS(sort));
    }

    private static String newGeneration() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    private static AttributeValue number(long value) {
        return AttributeValue.fromN(Long.toString(value));
    }

    private static IllegalStateException failed(String template, ContextId id, RuntimeException ex) {
        return new IllegalStateException(template.formatted(id), ex);
    }
}
