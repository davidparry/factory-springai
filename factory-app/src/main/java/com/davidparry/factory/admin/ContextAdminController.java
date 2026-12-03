package com.davidparry.factory.admin;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.core.Context;
import com.embabel.agent.spi.ContextRepository;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.memory.ContextCodec;
import com.davidparry.factory.adapter.memory.ContextUpdates;
import com.davidparry.factory.domain.memory.ContextId;

/**
 * Replaces or deletes an Embabel memory context. Each entry is one object: its {@code type} names
 * a factory class and its {@code payload} is that object as JSON, as {@code GET /api/admin/contexts/{id}}
 * shows them. Its slice and producer are read from the object, so the ones supplied are not kept. An
 * empty list clears the objects and leaves the id.
 */
@RestController
@RequestMapping("/api/admin/contexts")
@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })
public class ContextAdminController {

    private final ContextRepository contexts;

    private final ContextCodec codec;

    private final MemoryViews views;

    public ContextAdminController(ContextRepository contexts, ContextCodec codec, JsonMapper json,
            PropositionRepository propositions) {
        this.contexts = contexts;
        this.codec = codec;
        this.views = new MemoryViews(json, propositions);
    }

    /**
     * Replaces the objects of {@code id}. A missing context is not found; an entry that names no
     * factory class, or whose payload that class cannot read, is refused and nothing is replaced.
     */
    @PutMapping("/{id}")
    public Entries replace(@PathVariable String id, @RequestBody(required = false) Rewrite body) {
        String context = new ContextId(id).value();
        List<Rewrite.Entry> supplied = body == null || body.entries() == null ? List.of() : body.entries();
        List<Object> objects = objects(context, supplied);
        Context saved = ContextUpdates.replace(this.contexts, context, objects);
        if (saved == null) {
            throw new AdminController.NotFound("No context " + id);
        }
        return new Entries(context, this.views.entries(saved).stream()
                .map(entry -> new EntryView(entry.slice(), entry.type(), entry.payload(), entry.producer()))
                .toList());
    }

    /** Deletes {@code id}. A missing context is left as it is. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        Context stored = this.contexts.findById(new ContextId(id).value());
        if (stored != null) {
            this.contexts.delete(stored);
        }
    }

    private List<Object> objects(String context, List<Rewrite.Entry> supplied) {
        List<Map<String, String>> encoded = supplied.stream()
                .map(entry -> Map.of("type", String.valueOf(entry.type()), "value", String.valueOf(entry.payload())))
                .toList();
        try {
            return this.codec.context(context, 0, encoded).getObjects();
        }
        catch (RuntimeException ex) {
            throw new IllegalArgumentException("Context " + context + " cannot hold these entries: " + ex.getMessage(),
                    ex);
        }
    }

    /** The objects that should remain, in order. */
    public record Rewrite(List<Entry> entries) {

        /** One object to store: its class and its JSON. */
        public record Entry(String slice, String type, String payload, String producer) {
        }
    }

    /** The context after its objects were replaced. */
    public record Entries(String id, List<EntryView> entries) {
    }

    /** One stored object. */
    public record EntryView(String slice, String type, String payload, String producer) {
    }
}
