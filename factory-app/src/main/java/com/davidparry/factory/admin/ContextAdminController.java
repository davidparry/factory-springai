package com.davidparry.factory.admin;

import java.time.Clock;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.davidparry.factory.domain.memory.ContextEdit;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;

/**
 * Edits, replaces or deletes a memory context under its lock, the one a run takes to add what it
 * learned. An edit names the {@link MemoryContext#version()} it was made against and is refused once
 * another write has landed; a replacement may name one too. Bindings are kept. An empty replacement
 * clears the entries and leaves the id.
 */
@RestController
@RequestMapping("/api/admin/contexts")
@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })
public class ContextAdminController {

    private final ContextRepository contexts;

    private final ContextLocks locks;

    private final Clock clock;

    public ContextAdminController(ContextRepository contexts, ContextLocks locks, Clock clock) {
        this.contexts = contexts;
        this.locks = locks;
        this.clock = clock;
    }

    /**
     * Makes a person's edits to {@code id}: what they add or correct is theirs, and a corrected entry
     * still names the board entry it came from. A missing context is not found, and a version another
     * write has replaced is a conflict.
     */
    @PostMapping("/{id}/edits")
    public Entries edit(@PathVariable String id, @RequestBody Edits body) {
        if (body.version() == null || body.version().isBlank()) {
            throw new IllegalArgumentException("An edit names the version of the context it was made against");
        }
        List<ContextEdit> edits = body.edits() == null ? List.of()
                : body.edits().stream().map(Edits.Edit::typed).toList();
        if (edits.isEmpty()) {
            throw new IllegalArgumentException("An edit request makes at least one edit");
        }
        return write(id, body.version(), current -> current.edited(edits, Producer.human(), this.clock.millis()));
    }

    /**
     * Replaces the entries of {@code id} and keeps its bindings. An entry the context already held
     * keeps the board entry it came from. A missing context is not found, and a version another write
     * has replaced is a conflict.
     */
    @PutMapping("/{id}")
    public Entries replace(@PathVariable String id, @RequestBody(required = false) Rewrite body) {
        List<Rewrite.Entry> supplied = body == null || body.entries() == null ? List.of() : body.entries();
        long added = this.clock.millis();
        return write(id, body == null ? null : body.version(), current -> current.replaceEntries(supplied.stream()
                .map(entry -> new ContextEntry(new MemoryId(entry.slice()), entry.type(), entry.payload(),
                        entry.producer(), added))
                .map(entry -> current.entries().stream().filter(entry::sameContentAs).findFirst()
                        .map(held -> entry.withOrigin(held.origin())).orElse(entry))
                .toList()));
    }

    /** Deletes {@code id}. A missing context is left as it is. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        ContextId contextId = new ContextId(id);
        this.locks.withLock(contextId, () -> this.contexts.findById(contextId).ifPresent(this.contexts::delete));
    }

    private Entries write(String id, String version, UnaryOperator<MemoryContext> change) {
        ContextId contextId = new ContextId(id);
        AtomicReference<MemoryContext> saved = new AtomicReference<>();
        this.locks.withLock(contextId, () -> {
            MemoryContext current = this.contexts.findById(contextId)
                    .orElseThrow(() -> new AdminController.NotFound("No context " + id));
            if (version != null && !version.equals(current.version())) {
                throw new Stale("Context %s has changed since version %s; read it again".formatted(id, version));
            }
            saved.set(this.contexts.save(change.apply(current)));
        });
        MemoryContext context = saved.get();
        return new Entries(id, context.version(),
                context.entries().stream().map(ContextAdminController::view).toList());
    }

    private static EntryView view(ContextEntry entry) {
        return new EntryView(entry.slice().value(), entry.type(), entry.payload(), entry.producer(),
                entry.origin() == null ? null : entry.origin().toString());
    }

    /** The entries that should remain, in order, and optionally the version they replace. */
    public record Rewrite(String version, List<Entry> entries) {

        /** One entry to store. */
        public record Entry(String slice, String type, String payload, String producer) {
        }
    }

    /** Edits made together against {@code version} of the context. */
    public record Edits(String version, List<Edit> edits) {

        /**
         * One edit: {@code add} with a slice, type and payload, {@code correct} with an entry's
         * position and what it says instead, or {@code revoke} with an entry's position. Positions
         * count the entries of that version from zero, oldest first.
         */
        public record Edit(String kind, Integer position, String slice, String type, String payload) {

            ContextEdit typed() {
                return switch (this.kind == null ? "" : this.kind) {
                    case "add" -> new ContextEdit.Add(new MemoryId(this.slice), this.type, this.payload);
                    case "correct" -> new ContextEdit.Correct(place(), this.payload);
                    case "revoke" -> new ContextEdit.Revoke(place());
                    default -> throw new IllegalArgumentException(
                            "An edit's kind is add, correct or revoke, not " + this.kind);
                };
            }

            private int place() {
                if (this.position == null) {
                    throw new IllegalArgumentException("A %s edit names the position of its entry".formatted(this.kind));
                }
                return this.position;
            }
        }
    }

    /** The context after the write: its new version and its entries. */
    public record Entries(String id, String version, List<EntryView> entries) {
    }

    /** One stored entry, with the board entry it came from as {@code work#sequence}, if any. */
    public record EntryView(String slice, String type, String payload, String producer, String origin) {
    }

    /** A write made against a version of the context that another write has replaced. */
    static final class Stale extends RuntimeException {

        Stale(String message) {
            super(message);
        }
    }
}
