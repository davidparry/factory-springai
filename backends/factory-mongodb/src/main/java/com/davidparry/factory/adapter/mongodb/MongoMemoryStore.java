package com.davidparry.factory.adapter.mongodb;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.bson.Document;
import org.bson.conversions.Bson;

import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.memory.MemoryConflictException;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.mongodb.MongoException;
import com.mongodb.client.ClientSession;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;

import static com.mongodb.client.model.Filters.and;
import static com.mongodb.client.model.Filters.eq;

/**
 * MongoDB board: a {@code boards} document holds each work's head and {@code board_entries} holds
 * the entries, unique on work and sequence. An append or hide is one transaction that moves the
 * head only from the value the writer read, so a writer that did not pass the head it read is
 * refused and nothing is stored.
 */
public final class MongoMemoryStore implements MemoryStore {

    private final MongoMemoryCollections mongo;

    private final MongoCollection<Document> boards;

    private final MongoCollection<Document> entries;

    private final Clock clock;

    public MongoMemoryStore(MongoMemoryCollections mongo, Clock clock) {
        this.mongo = Objects.requireNonNull(mongo, "mongo");
        this.boards = mongo.collection(MongoMemoryCollections.BOARDS);
        this.entries = mongo.collection(MongoMemoryCollections.BOARD_ENTRIES);
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public long head(WorkId work) {
        Objects.requireNonNull(work, "work");
        try {
            Document board = this.boards.find(eq("_id", work.value())).first();
            return board == null ? 0 : board.get("head", Number.class).longValue();
        }
        catch (MongoException ex) {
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
        Instant now = this.clock.instant();
        try {
            return this.mongo.inTransaction(session -> {
                long actual = lockHead(session, work);
                if (actual != expectedHead) {
                    throw new MemoryConflictException(work, expectedHead, actual, producer);
                }
                List<MemoryEntry> appended = new ArrayList<>(additions.size());
                List<Document> documents = new ArrayList<>(additions.size());
                long next = expectedHead;
                for (NewEntry addition : additions) {
                    MemoryEntry entry = new MemoryEntry(work, ++next, addition.slice(), addition.type(),
                            addition.payload(), producer, now, false);
                    appended.add(entry);
                    documents.add(new Document(MemoryDocuments.entry(entry)));
                }
                moveHead(session, work, expectedHead, next);
                this.entries.insertMany(session, documents);
                return List.copyOf(appended);
            });
        }
        catch (MemoryConflictException | IllegalArgumentException ex) {
            throw ex;
        }
        catch (RuntimeException ex) {
            throw failed("The board for work '%s' could not be written", work, ex);
        }
    }

    @Override
    public MemoryEntry hide(WorkId work, long expectedHead, long sequence) {
        Objects.requireNonNull(work, "work");
        try {
            return this.mongo.inTransaction(session -> {
                long actual = lockHead(session, work);
                if (actual != expectedHead) {
                    throw new MemoryConflictException(work, expectedHead, actual);
                }
                Document found = this.entries.find(session, entry(work, sequence)).first();
                if (found == null) {
                    throw new IllegalArgumentException("Work '%s' has no entry %d".formatted(work, sequence));
                }
                MemoryEntry entry = MemoryDocuments.entry(found);
                if (entry.hidden()) {
                    return entry;
                }
                this.entries.updateOne(session, entry(work, sequence), Updates.set("hidden", true));
                moveHead(session, work, expectedHead, expectedHead + 1);
                return entry.asHidden();
            });
        }
        catch (MemoryConflictException | IllegalArgumentException ex) {
            throw ex;
        }
        catch (RuntimeException ex) {
            throw failed("The board for work '%s' could not be written", work, ex);
        }
    }

    @Override
    public List<MemoryEntry> history(WorkId work) {
        Objects.requireNonNull(work, "work");
        try {
            List<MemoryEntry> history = new ArrayList<>();
            for (Document document : this.entries.find(eq("work", work.value())).sort(Sorts.ascending("sequence"))) {
                history.add(MemoryDocuments.entry(document));
            }
            return List.copyOf(history);
        }
        catch (MongoException ex) {
            throw failed("The board for work '%s' could not be read", work, ex);
        }
    }

    /** Creates the board at head 0 if needed and reads its head. */
    private long lockHead(ClientSession session, WorkId work) {
        Document board = this.boards.findOneAndUpdate(session, eq("_id", work.value()), Updates.setOnInsert("head", 0L),
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER));
        return Objects.requireNonNull(board, "board").get("head", Number.class).longValue();
    }

    /** A concurrent writer that moved the head first makes this conflict, and the driver retries the transaction. */
    private void moveHead(ClientSession session, WorkId work, long from, long to) {
        long moved = this.boards.updateOne(session, and(eq("_id", work.value()), eq("head", from)),
                Updates.set("head", to)).getModifiedCount();
        if (moved != 1) {
            throw new MemoryConflictException(work, from, lockHead(session, work));
        }
    }

    private static Bson entry(WorkId work, long sequence) {
        return and(eq("work", work.value()), eq("sequence", sequence));
    }

    private static IllegalStateException failed(String template, WorkId work, RuntimeException ex) {
        return new IllegalStateException(template.formatted(work), ex);
    }
}
