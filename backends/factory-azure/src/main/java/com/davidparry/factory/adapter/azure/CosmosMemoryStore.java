package com.davidparry.factory.adapter.azure;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.azure.cosmos.CosmosException;
import com.azure.cosmos.models.CosmosBatch;
import com.azure.cosmos.models.CosmosBatchResponse;
import com.azure.cosmos.models.PartitionKey;

import com.davidparry.factory.adapter.azure.CosmosMemoryContainers.Stored;
import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Cosmos DB board: one partition per work, holding a {@code head} document and one document per
 * entry. An append or hide is one transactional batch whose write to the head names the ETag the
 * writer read it with, or creates the head of a new board, so a writer that did not pass the head
 * it read is refused and nothing is stored. The head takes one of a batch's 100 operations, so an
 * append takes at most 99 entries.
 */
public final class CosmosMemoryStore implements MemoryStore {

    private static final String HEAD = "head";

    /** How often a batch that collided with another writer on the head is sent again. */
    private static final int ATTEMPTS = 10;

    private final CosmosMemoryContainers containers;

    private final Clock clock;

    public CosmosMemoryStore(CosmosMemoryContainers containers, Clock clock) {
        this.containers = Objects.requireNonNull(containers, "containers");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public long head(WorkId work) {
        Objects.requireNonNull(work, "work");
        try {
            return position(readHead(work));
        }
        catch (CosmosException ex) {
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
        String what = "An append to work '%s'".formatted(work);
        try {
            if (expectedHead < 0) {
                throw new MemoryConflictException(work, expectedHead, position(readHead(work)), producer);
            }
            Instant now = this.clock.instant();
            List<MemoryEntry> appended = new ArrayList<>(additions.size());
            long next = expectedHead;
            for (NewEntry addition : additions) {
                appended.add(new MemoryEntry(work, ++next, addition.slice(), addition.type(), addition.payload(),
                        producer, now, false));
            }
            for (int attempt = 1;; attempt++) {
                Stored head = readHead(work);
                long actual = position(head);
                if (actual != expectedHead) {
                    throw new MemoryConflictException(work, expectedHead, actual, producer);
                }
                CosmosBatch batch = CosmosBatch.createCosmosBatch(new PartitionKey(work.value()));
                moveHead(batch, work, head, next);
                appended.forEach(entry -> batch.createItemOperation(document(entry)));
                CosmosBatchResponse response = this.containers.execute(this.containers.board(), batch, what);
                if (response.isSuccessStatusCode()) {
                    return List.copyOf(appended);
                }
                if (!CosmosMemoryContainers.raced(response) || attempt == ATTEMPTS) {
                    throw CosmosMemoryContainers.failure(what, response);
                }
                CosmosMemoryContainers.pause(attempt);
            }
        }
        catch (CosmosException ex) {
            throw failed("The board for work '%s' could not be written", work, ex);
        }
    }

    @Override
    public MemoryEntry hide(WorkId work, long expectedHead, long sequence) {
        Objects.requireNonNull(work, "work");
        String what = "A hide on work '%s'".formatted(work);
        try {
            for (int attempt = 1;; attempt++) {
                Stored head = readHead(work);
                long actual = position(head);
                if (actual != expectedHead) {
                    throw new MemoryConflictException(work, expectedHead, actual);
                }
                Stored found = this.containers.read(this.containers.board(), entryId(sequence), work.value());
                if (found == null) {
                    throw new IllegalArgumentException("Work '%s' has no entry %d".formatted(work, sequence));
                }
                MemoryEntry entry = MemoryDocuments.entry(found.document());
                if (entry.hidden()) {
                    return entry;
                }
                CosmosBatch batch = CosmosBatch.createCosmosBatch(new PartitionKey(work.value()));
                moveHead(batch, work, head, expectedHead + 1);
                batch.replaceItemOperation(entryId(sequence), document(entry.asHidden()),
                        CosmosMemoryContainers.ifMatch(found.etag()));
                CosmosBatchResponse response = this.containers.execute(this.containers.board(), batch, what);
                if (response.isSuccessStatusCode()) {
                    return entry.asHidden();
                }
                if (!CosmosMemoryContainers.raced(response) || attempt == ATTEMPTS) {
                    throw CosmosMemoryContainers.failure(what, response);
                }
                CosmosMemoryContainers.pause(attempt);
            }
        }
        catch (CosmosException ex) {
            throw failed("The board for work '%s' could not be written", work, ex);
        }
    }

    @Override
    public List<MemoryEntry> history(WorkId work) {
        Objects.requireNonNull(work, "work");
        try {
            return this.containers
                    .query(this.containers.board(), work.value(), CosmosMemoryContainers.DOCUMENT,
                            "SELECT * FROM c WHERE c.kind = 'entry' ORDER BY c.sequence")
                    .stream()
                    .map(MemoryDocuments::entry)
                    .toList();
        }
        catch (CosmosException ex) {
            throw failed("The board for work '%s' could not be read", work, ex);
        }
    }

    private Stored readHead(WorkId work) {
        return this.containers.read(this.containers.board(), HEAD, work.value());
    }

    /** Moves the head, but only from the version the writer read; a new board's head is created. */
    private static void moveHead(CosmosBatch batch, WorkId work, Stored head, long to) {
        Map<String, Object> moved = Map.of("id", HEAD, "work", work.value(), "kind", HEAD, "head", to);
        if (head == null) {
            batch.createItemOperation(moved);
        }
        else {
            batch.replaceItemOperation(HEAD, moved, CosmosMemoryContainers.ifMatch(head.etag()));
        }
    }

    private static long position(Stored head) {
        return head == null ? 0 : head.number("head");
    }

    private static Map<String, Object> document(MemoryEntry entry) {
        Map<String, Object> document = MemoryDocuments.entry(entry);
        document.put("id", entryId(entry.sequence()));
        document.put("kind", "entry");
        return document;
    }

    private static String entryId(long sequence) {
        return "entry-%019d".formatted(sequence);
    }

    private static IllegalStateException failed(String template, WorkId work, RuntimeException ex) {
        return new IllegalStateException(template.formatted(work), ex);
    }
}
