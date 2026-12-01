package com.davidparry.factory.admin;

import java.time.Clock;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.davidparry.factory.domain.memory.MemoryId;

/**
 * Replaces or deletes a memory context. Bindings are kept when the entries are replaced. An empty
 * list clears the entries and leaves the id.
 */
@RestController
@RequestMapping("/api/admin/contexts")
@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })
public class ContextAdminController {

    private final ContextRepository contexts;

    private final Clock clock;

    public ContextAdminController(ContextRepository contexts, Clock clock) {
        this.contexts = contexts;
        this.clock = clock;
    }

    /** Replaces the entries of {@code id} and keeps its bindings. A missing context is not found. */
    @PutMapping("/{id}")
    public Entries replace(@PathVariable String id, @RequestBody(required = false) Rewrite body) {
        ContextId contextId = new ContextId(id);
        MemoryContext current = this.contexts.findById(contextId)
                .orElseThrow(() -> new AdminController.NotFound("No context " + id));
        List<Rewrite.Entry> supplied = body == null || body.entries() == null ? List.of() : body.entries();
        long added = this.clock.millis();
        List<ContextEntry> entries = supplied.stream()
                .map(entry -> new ContextEntry(new MemoryId(entry.slice()), entry.type(), entry.payload(),
                        entry.producer(), added))
                .toList();
        MemoryContext saved = this.contexts.save(current.replaceEntries(entries));
        return new Entries(id, saved.entries().stream().map(ContextAdminController::view).toList());
    }

    /** Deletes {@code id}. A missing context is left as it is. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        this.contexts.findById(new ContextId(id)).ifPresent(this.contexts::delete);
    }

    private static EntryView view(ContextEntry entry) {
        return new EntryView(entry.slice().value(), entry.type(), entry.payload(), entry.producer());
    }

    /** The entries that should remain, in order. */
    public record Rewrite(List<Entry> entries) {

        /** One entry to store. */
        public record Entry(String slice, String type, String payload, String producer) {
        }
    }

    /** The context after its entries were replaced. */
    public record Entries(String id, List<EntryView> entries) {
    }

    /** One stored entry. */
    public record EntryView(String slice, String type, String payload, String producer) {
    }
}
