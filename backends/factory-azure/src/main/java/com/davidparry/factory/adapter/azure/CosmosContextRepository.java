package com.davidparry.factory.adapter.azure;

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

import com.azure.cosmos.CosmosException;
import com.azure.cosmos.models.CosmosBatch;
import com.azure.cosmos.models.CosmosBatchResponse;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.models.SqlParameter;

import com.davidparry.factory.adapter.azure.CosmosMemoryContainers.Stored;
import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryContext;

/**
 * Cosmos DB contexts: one partition per context, holding a {@code meta} document and the entries
 * and bindings of the context's current generation. {@code meta} names that generation and the
 * next entry position, and readers see only what it names.
 * <p>
 * A save writes a whole new generation that no reader looks at yet, then points {@code meta} at
 * it in one write, so readers see the old context or the new one and a save has no size limit
 * beyond Cosmos DB's 2 MB per entry; the last of two concurrent saves wins. {@link #addEntries}
 * is one transactional batch whose write to {@code meta} names the ETag it was read with, or
 * creates {@code meta} for a context not yet stored, so concurrent additions retry instead of
 * racing for positions; it takes at most 99 new entries at once. Entries are keyed by content, so
 * a second copy is refused natively. Nothing is dropped to a window size.
 */
public final class CosmosContextRepository implements ContextRepository {

    private static final Logger log = LoggerFactory.getLogger(CosmosContextRepository.class);

    private static final String META = "meta";

    /** How often a write or read that raced another writer starts over. */
    private static final int ATTEMPTS = 50;

    private final CosmosMemoryContainers containers;

    public CosmosContextRepository(CosmosMemoryContainers containers) {
        this.containers = Objects.requireNonNull(containers, "containers");
    }

    @Override
    public MemoryContext create() {
        return createWithId(new ContextId(UUID.randomUUID().toString()));
    }

    @Override
    public MemoryContext createWithId(ContextId id) {
        Objects.requireNonNull(id, "id");
        try {
            this.containers.contexts().createItem(meta(id, newGeneration(), 0), partition(id),
                    new CosmosItemRequestOptions());
        }
        catch (CosmosException ex) {
            if (ex.getStatusCode() == CosmosMemoryContainers.CONFLICT) {
                throw new IllegalStateException("A memory context with id " + id + " already exists");
            }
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
        List<Map<String, Object>> documents = new ArrayList<>();
        int position = 0;
        for (ContextEntry entry : context.entries()) {
            documents.add(entry(id, generation, position++, entry));
        }
        int bound = 0;
        for (Map.Entry<String, ContextEntry> binding : context.bindings().entrySet()) {
            documents.add(binding(id, generation, bound++, binding.getKey(), binding.getValue()));
        }
        documents.forEach(document -> CosmosMemoryContainers.checked(document, what));
        try {
            this.containers.createAll(this.containers.contexts(), id.value(), documents, what);
        }
        catch (CosmosException | IllegalStateException ex) {
            removeGeneration(id, generation);
            throw failed("Memory context '%s' could not be written", id, ex);
        }
        try {
            for (int attempt = 1;; attempt++) {
                Stored meta = this.containers.read(this.containers.contexts(), META, id.value());
                Map<String, Object> pointed = meta(id, generation, context.entries().size());
                try {
                    if (meta == null) {
                        this.containers.contexts().createItem(pointed, partition(id), new CosmosItemRequestOptions());
                    }
                    else {
                        this.containers.contexts().replaceItem(pointed, META, partition(id),
                                new CosmosItemRequestOptions().setIfMatchETag(meta.etag()));
                        removeGeneration(id, meta.text("generation"));
                    }
                    return context;
                }
                catch (CosmosException ex) {
                    if (!racedOn(ex) || attempt == ATTEMPTS) {
                        throw ex;
                    }
                    CosmosMemoryContainers.pause(Math.min(attempt, 4));
                }
            }
        }
        catch (CosmosException ex) {
            // meta may name the new generation even so, so it stays.
            throw failed("Memory context '%s' could not be written", id, ex);
        }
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
                Stored meta = this.containers.read(this.containers.contexts(), META, id.value());
                String generation = meta == null ? newGeneration() : meta.text("generation");
                long next = meta == null ? 0 : meta.number("next");
                Set<String> held = meta == null ? Set.of() : held(id, generation, distinct.keySet());
                List<Map<String, Object>> added = new ArrayList<>();
                long position = next;
                for (Map.Entry<String, ContextEntry> adding : distinct.entrySet()) {
                    if (!held.contains(adding.getKey())) {
                        added.add(entry(id, generation, position++, adding.getValue()));
                    }
                }
                if (meta != null && added.isEmpty()) {
                    return 0;
                }
                CosmosBatch batch = CosmosBatch.createCosmosBatch(partition(id));
                if (meta == null) {
                    batch.createItemOperation(meta(id, generation, position));
                }
                else {
                    batch.replaceItemOperation(META, meta(id, generation, position),
                            CosmosMemoryContainers.ifMatch(meta.etag()));
                }
                added.forEach(batch::createItemOperation);
                CosmosBatchResponse response = this.containers.execute(this.containers.contexts(), batch, what);
                if (response.isSuccessStatusCode()) {
                    return added.size();
                }
                if (!CosmosMemoryContainers.raced(response) || attempt == ATTEMPTS) {
                    throw CosmosMemoryContainers.failure(what, response);
                }
                CosmosMemoryContainers.pause(Math.min(attempt, 4));
            }
        }
        catch (CosmosException ex) {
            throw failed("Memory context '%s' could not be written", id, ex);
        }
    }

    @Override
    public Optional<MemoryContext> findById(ContextId id) {
        Objects.requireNonNull(id, "id");
        try {
            for (int attempt = 1;; attempt++) {
                Stored meta = this.containers.read(this.containers.contexts(), META, id.value());
                if (meta == null) {
                    return Optional.empty();
                }
                String generation = meta.text("generation");
                List<Map<String, Object>> documents = this.containers.query(this.containers.contexts(), id.value(),
                        CosmosMemoryContainers.DOCUMENT,
                        "SELECT * FROM c WHERE c.generation = @generation AND c.kind != 'meta'",
                        new SqlParameter("@generation", generation));
                Stored after = this.containers.read(this.containers.contexts(), META, id.value());
                if (after == null) {
                    return Optional.empty();
                }
                if (!generation.equals(after.text("generation")) && attempt < ATTEMPTS) {
                    continue;
                }
                return Optional.of(context(id, documents, meta.number("next")));
            }
        }
        catch (CosmosException ex) {
            throw failed("Memory context '%s' could not be read", id, ex);
        }
    }

    @Override
    public void delete(MemoryContext context) {
        Objects.requireNonNull(context, "context");
        ContextId id = context.id();
        try {
            for (int attempt = 1;; attempt++) {
                Stored meta = this.containers.read(this.containers.contexts(), META, id.value());
                if (meta == null) {
                    return;
                }
                try {
                    this.containers.contexts().deleteItem(META, partition(id),
                            new CosmosItemRequestOptions().setIfMatchETag(meta.etag()));
                    removeGeneration(id, meta.text("generation"));
                    return;
                }
                catch (CosmosException ex) {
                    boolean gone = CosmosMemoryContainers.missingDocument(ex);
                    if (!(gone || racedOn(ex)) || attempt == ATTEMPTS) {
                        throw ex;
                    }
                }
            }
        }
        catch (CosmosException ex) {
            throw failed("Memory context '%s' could not be written", id, ex);
        }
    }

    /**
     * The context as {@code meta} named it: entries a concurrent addition wrote past the position
     * read with it are left out, so the read is one moment's context.
     */
    private static MemoryContext context(ContextId id, List<Map<String, Object>> documents, long next) {
        List<Map<String, Object>> entries = new ArrayList<>();
        List<Map<String, Object>> bindings = new ArrayList<>();
        for (Map<String, Object> document : documents) {
            ("binding".equals(document.get("kind")) ? bindings : entries).add(document);
        }
        Comparator<Map<String, Object>> byPosition = Comparator
                .comparingLong(document -> CosmosMemoryContainers.number(document, "position"));
        entries.sort(byPosition);
        bindings.sort(byPosition);
        MemoryContext context = new MemoryContext(id);
        for (Map<String, Object> entry : entries) {
            if (CosmosMemoryContainers.number(entry, "position") < next) {
                context.add(MemoryDocuments.contextEntry(entry));
            }
        }
        for (Map<String, Object> binding : bindings) {
            context.bind(binding.get("name").toString(), MemoryDocuments.contextEntry(binding));
        }
        return context;
    }

    /** Which of the content keys the generation already holds. */
    private Set<String> held(ContextId id, String generation, Set<String> contentKeys) {
        return new HashSet<>(this.containers.query(this.containers.contexts(), id.value(), String.class,
                "SELECT VALUE c.contentKey FROM c WHERE c.kind = 'entry' AND c.generation = @generation "
                        + "AND ARRAY_CONTAINS(@keys, c.contentKey)",
                new SqlParameter("@generation", generation), new SqlParameter("@keys", List.copyOf(contentKeys))));
    }

    /** Removes a generation nobody reads any more; one left behind only takes space. */
    private void removeGeneration(ContextId id, String generation) {
        try {
            List<String> ids = this.containers.query(this.containers.contexts(), id.value(), String.class,
                    "SELECT VALUE c.id FROM c WHERE c.generation = @generation AND c.kind != 'meta'",
                    new SqlParameter("@generation", generation));
            this.containers.deleteAll(this.containers.contexts(), id.value(), ids,
                    "Unused entries of memory context '%s'".formatted(id));
        }
        catch (CosmosException | IllegalStateException ex) {
            log.warn("Unused entries of memory context '{}' could not be removed; nothing reads them", id, ex);
        }
    }

    private static Map<String, Object> meta(ContextId id, String generation, long next) {
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("id", META);
        document.put("context", id.value());
        document.put("kind", META);
        document.put("generation", generation);
        document.put("next", next);
        return document;
    }

    private static Map<String, Object> entry(ContextId id, String generation, long position, ContextEntry entry) {
        String contentKey = MemoryDocuments.contentKey(entry);
        Map<String, Object> document = MemoryDocuments.contextEntry(entry);
        document.put("id", "g-" + generation + "-e-" + contentKey);
        document.put("context", id.value());
        document.put("kind", "entry");
        document.put("generation", generation);
        document.put("contentKey", contentKey);
        document.put("position", position);
        return document;
    }

    private static Map<String, Object> binding(ContextId id, String generation, long position, String name,
            ContextEntry entry) {
        Map<String, Object> document = MemoryDocuments.contextEntry(entry);
        document.put("id", "g-%s-b-%010d".formatted(generation, position));
        document.put("context", id.value());
        document.put("kind", "binding");
        document.put("generation", generation);
        document.put("name", name);
        document.put("position", position);
        return document;
    }

    /** Whether another writer changed or created the document first, so a fresh read may succeed. */
    private static boolean racedOn(CosmosException ex) {
        return ex.getStatusCode() == CosmosMemoryContainers.PRECONDITION_FAILED
                || ex.getStatusCode() == CosmosMemoryContainers.CONFLICT;
    }

    private static PartitionKey partition(ContextId id) {
        return new PartitionKey(id.value());
    }

    private static String newGeneration() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    private static IllegalStateException failed(String template, ContextId id, RuntimeException ex) {
        return new IllegalStateException(template.formatted(id), ex);
    }
}
