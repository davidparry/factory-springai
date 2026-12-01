package com.davidparry.factory.adapter.aws;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * DynamoDB board: one partition per work, holding a {@code HEAD} item and one item per entry in
 * sequence order. An append or hide is one transaction whose write to {@code HEAD} holds only while
 * the head is still the one the writer read, so a writer working from a stale head is refused with
 * {@link MemoryConflictException} and nothing is stored. The head takes one of a transaction's 100
 * writes, so an append takes at most 99 entries.
 */
public final class DynamoMemoryStore implements MemoryStore {

    private static final String HEAD = "HEAD";

    /** How often a transaction that collided with another one on the head is sent again. */
    private static final int ATTEMPTS = 10;

    private final DynamoMemoryTables tables;

    private final Clock clock;

    public DynamoMemoryStore(DynamoMemoryTables tables, Clock clock) {
        this.tables = Objects.requireNonNull(tables, "tables");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public long head(WorkId work) {
        Objects.requireNonNull(work, "work");
        try {
            return readHead(work);
        }
        catch (SdkException ex) {
            throw failed("The board for work '%s' could not be read", work, ex);
        }
    }

    @Override
    public List<MemoryEntry> append(WorkId work, long expectedHead, Producer producer, List<NewEntry> entries) {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(producer, "producer");
        List<NewEntry> additions = List.copyOf(Objects.requireNonNull(entries, "entries"));
        if (additions.isEmpty()) {
            throw new IllegalArgumentException("An append needs at least one entry");
        }
        try {
            if (expectedHead < 0) {
                throw new MemoryConflictException(work, expectedHead, readHead(work), producer);
            }
            Instant now = this.clock.instant();
            List<MemoryEntry> appended = new ArrayList<>(additions.size());
            List<TransactWriteItem> writes = new ArrayList<>(additions.size() + 1);
            long next = expectedHead;
            for (NewEntry addition : additions) {
                MemoryEntry entry = new MemoryEntry(work, ++next, addition.slice(), addition.type(), addition.payload(),
                        producer, now, false);
                appended.add(entry);
                writes.add(TransactWriteItem.builder()
                        .put(put -> put.tableName(this.tables.board())
                                .item(item(entry))
                                .conditionExpression("attribute_not_exists(#sk)")
                                .expressionAttributeNames(Map.of("#sk", "sk")))
                        .build());
            }
            writes.addFirst(moveHead(work, expectedHead, next));
            for (int attempt = 1;; attempt++) {
                try {
                    this.tables.transact(writes, "An append to work '%s'".formatted(work));
                    return List.copyOf(appended);
                }
                catch (TransactionCanceledException ex) {
                    long actual = readHead(work);
                    if (DynamoMemoryTables.conditionFailed(ex, 0) || actual != expectedHead) {
                        throw new MemoryConflictException(work, expectedHead, actual, producer);
                    }
                    if (attempt == ATTEMPTS) {
                        throw failed("The board for work '%s' could not be written", work, ex);
                    }
                    DynamoMemoryTables.pause(attempt);
                }
            }
        }
        catch (SdkException ex) {
            throw failed("The board for work '%s' could not be written", work, ex);
        }
    }

    @Override
    public MemoryEntry hide(WorkId work, long expectedHead, long sequence) {
        Objects.requireNonNull(work, "work");
        try {
            for (int attempt = 1;; attempt++) {
                long actual = readHead(work);
                if (actual != expectedHead) {
                    throw new MemoryConflictException(work, expectedHead, actual);
                }
                Map<String, AttributeValue> found = this.tables.get(this.tables.board(), key(work, entry(sequence)));
                if (found == null) {
                    throw new IllegalArgumentException("Work '%s' has no entry %d".formatted(work, sequence));
                }
                MemoryEntry entry = MemoryDocuments.entry(DynamoItems.fields(found));
                if (entry.hidden()) {
                    return entry;
                }
                try {
                    this.tables.transact(List.of(moveHead(work, expectedHead, expectedHead + 1), hideEntry(work, sequence)),
                            "A hide on work '%s'".formatted(work));
                    return entry.asHidden();
                }
                catch (TransactionCanceledException ex) {
                    if (attempt == ATTEMPTS) {
                        throw failed("The board for work '%s' could not be written", work, ex);
                    }
                    DynamoMemoryTables.pause(attempt);
                }
            }
        }
        catch (SdkException ex) {
            throw failed("The board for work '%s' could not be written", work, ex);
        }
    }

    @Override
    public List<MemoryEntry> history(WorkId work) {
        Objects.requireNonNull(work, "work");
        try {
            List<MemoryEntry> history = new ArrayList<>();
            for (Map<String, AttributeValue> item : this.tables.query(this.tables.board(), "work", work.value(), "ENTRY#")) {
                history.add(MemoryDocuments.entry(DynamoItems.fields(item)));
            }
            return List.copyOf(history);
        }
        catch (SdkException ex) {
            throw failed("The board for work '%s' could not be read", work, ex);
        }
    }

    private long readHead(WorkId work) {
        Map<String, AttributeValue> head = this.tables.get(this.tables.board(), key(work, HEAD));
        return head == null ? 0 : Long.parseLong(head.get("head").n());
    }

    /** Moves the head, but only from where the writer read it; a new board starts at 0. */
    private TransactWriteItem moveHead(WorkId work, long from, long to) {
        return TransactWriteItem.builder()
                .update(update -> update.tableName(this.tables.board())
                        .key(key(work, HEAD))
                        .updateExpression("SET #head = :to")
                        .conditionExpression(from == 0 ? "attribute_not_exists(#head) OR #head = :from" : "#head = :from")
                        .expressionAttributeNames(Map.of("#head", "head"))
                        .expressionAttributeValues(Map.of(":from", number(from), ":to", number(to))))
                .build();
    }

    private TransactWriteItem hideEntry(WorkId work, long sequence) {
        return TransactWriteItem.builder()
                .update(update -> update.tableName(this.tables.board())
                        .key(key(work, entry(sequence)))
                        .updateExpression("SET #hidden = :hidden")
                        .conditionExpression("attribute_exists(#sk) AND #hidden = :shown")
                        .expressionAttributeNames(Map.of("#hidden", "hidden", "#sk", "sk"))
                        .expressionAttributeValues(Map.of(":hidden", AttributeValue.fromBool(true), ":shown",
                                AttributeValue.fromBool(false))))
                .build();
    }

    private static Map<String, AttributeValue> item(MemoryEntry entry) {
        Map<String, AttributeValue> item = DynamoItems.item(MemoryDocuments.entry(entry));
        item.put("sk", AttributeValue.fromS(entry(entry.sequence())));
        return item;
    }

    private static Map<String, AttributeValue> key(WorkId work, String sort) {
        return Map.of("work", AttributeValue.fromS(work.value()), "sk", AttributeValue.fromS(sort));
    }

    /** Zero-padded, so entries sort by sequence. */
    private static String entry(long sequence) {
        return "ENTRY#%019d".formatted(sequence);
    }

    private static AttributeValue number(long value) {
        return AttributeValue.fromN(Long.toString(value));
    }

    private static IllegalStateException failed(String template, WorkId work, RuntimeException ex) {
        return new IllegalStateException(template.formatted(work), ex);
    }
}
