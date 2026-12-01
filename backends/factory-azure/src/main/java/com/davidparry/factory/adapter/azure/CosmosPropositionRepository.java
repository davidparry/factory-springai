package com.davidparry.factory.adapter.azure;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.azure.cosmos.CosmosException;
import com.azure.cosmos.models.CosmosBatch;
import com.azure.cosmos.models.CosmosBatchResponse;
import com.azure.cosmos.models.CosmosPatchOperations;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.models.SqlParameter;

import com.davidparry.factory.adapter.azure.CosmosMemoryContainers.Stored;
import com.davidparry.factory.adapter.memory.MemoryDocuments;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.memory.ContextId;

/**
 * Cosmos DB propositions, partitioned by context and keyed by an id from a patch increment on a
 * counter document. An {@code active-} marker per subject is written in the same transactional
 * batch as the proposition, so a context holds one active proposition per subject; the marker's
 * id is a hash of the subject, which may be longer than an id allows or hold characters it may
 * not. An update replaces the version it read, named by its ETag; one that raced another writer
 * reads again, so the last of two concurrent updates wins. {@link #findById} and
 * {@link #touchAccessed} find a proposition's context with a query across partitions. Only the
 * context is narrowed in Cosmos DB; the rest of a query stays in {@link PropositionQuery#select}.
 */
public final class CosmosPropositionRepository implements PropositionRepository {

    /** How often an update that raced another one on the same proposition starts over. */
    private static final int ATTEMPTS = 10;

    private final CosmosMemoryContainers containers;

    public CosmosPropositionRepository(CosmosMemoryContainers containers) {
        this.containers = Objects.requireNonNull(containers, "containers");
    }

    @Override
    public Proposition save(Proposition proposition) {
        Objects.requireNonNull(proposition, "proposition");
        try {
            return proposition.id() == null ? insert(proposition.withId(UUID.randomUUID())) : update(proposition);
        }
        catch (CosmosException ex) {
            throw written(proposition, ex);
        }
    }

    @Override
    public Optional<Proposition> findById(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        try {
            return this.containers
                    .query(this.containers.propositions(), null, CosmosMemoryContainers.DOCUMENT,
                            "SELECT * FROM c WHERE c.kind = 'proposition' AND c.id = @id",
                            new SqlParameter("@id", id.toString()))
                    .stream()
                    .findFirst()
                    .map(MemoryDocuments::proposition);
        }
        catch (CosmosException ex) {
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
        List<String> wanted = ids.stream().filter(Objects::nonNull).distinct().map(UUID::toString).toList();
        if (wanted.isEmpty()) {
            return;
        }
        try {
            List<Map<String, Object>> homes = this.containers.query(this.containers.propositions(), null,
                    CosmosMemoryContainers.DOCUMENT,
                    "SELECT c.id, c.context FROM c WHERE c.kind = 'proposition' AND ARRAY_CONTAINS(@ids, c.id)",
                    new SqlParameter("@ids", wanted));
            for (Map<String, Object> home : homes) {
                touch(home.get("id").toString(), home.get("context").toString(), now);
            }
        }
        catch (CosmosException ex) {
            throw new IllegalStateException("Proposition access times could not be written", ex);
        }
    }

    private Proposition insert(Proposition saved) {
        CosmosBatch batch = CosmosBatch.createCosmosBatch(partition(saved.context()));
        batch.createItemOperation(document(saved));
        boolean active = saved.status() == PropositionStatus.ACTIVE;
        if (active) {
            batch.createItemOperation(marker(saved));
        }
        CosmosBatchResponse response = this.containers.execute(this.containers.propositions(), batch, what(saved));
        if (response.isSuccessStatusCode()) {
            return saved;
        }
        if (active && CosmosMemoryContainers.refused(response, 1, CosmosMemoryContainers.CONFLICT)) {
            throw activeTaken(saved);
        }
        throw CosmosMemoryContainers.failure(what(saved), response);
    }

    /** Replaces the stored version it read, moving the subject's marker along with it. */
    private Proposition update(Proposition proposition) {
        String context = proposition.context().value();
        for (int attempt = 1;; attempt++) {
            Stored stored = this.containers.read(this.containers.propositions(), proposition.id().toString(),
                    context);
            if (stored == null) {
                throw new IllegalStateException("Proposition %s is not stored".formatted(proposition.id()));
            }
            Proposition old = MemoryDocuments.proposition(stored.document());
            boolean wasActive = old.status() == PropositionStatus.ACTIVE;
            boolean isActive = proposition.status() == PropositionStatus.ACTIVE;
            boolean sameSubject = old.subject().equals(proposition.subject());
            CosmosBatch batch = CosmosBatch.createCosmosBatch(partition(proposition.context()));
            batch.replaceItemOperation(proposition.id().toString(), document(proposition),
                    CosmosMemoryContainers.ifMatch(stored.etag()));
            if (wasActive && !(isActive && sameSubject)) {
                Stored marker = this.containers.read(this.containers.propositions(), markerId(old.subject()), context);
                if (marker != null && old.id().toString().equals(marker.text("holder"))) {
                    batch.deleteItemOperation(markerId(old.subject()), CosmosMemoryContainers.ifMatch(marker.etag()));
                }
            }
            int claim = -1;
            if (isActive && !(wasActive && sameSubject)) {
                Stored marker = this.containers.read(this.containers.propositions(), markerId(proposition.subject()),
                        context);
                if (marker == null) {
                    claim = batch.getOperations().size();
                    batch.createItemOperation(marker(proposition));
                }
                else if (!proposition.id().toString().equals(marker.text("holder"))) {
                    throw activeTaken(proposition);
                }
            }
            CosmosBatchResponse response = this.containers.execute(this.containers.propositions(), batch,
                    what(proposition));
            if (response.isSuccessStatusCode()) {
                return proposition;
            }
            if (claim >= 0 && CosmosMemoryContainers.refused(response, claim, CosmosMemoryContainers.CONFLICT)) {
                throw activeTaken(proposition);
            }
            if (!CosmosMemoryContainers.raced(response) || attempt == ATTEMPTS) {
                throw CosmosMemoryContainers.failure(what(proposition), response);
            }
            CosmosMemoryContainers.pause(attempt);
        }
    }

    private void touch(String id, String context, Instant now) {
        try {
            this.containers.propositions().patchItem(id, new PartitionKey(context),
                    CosmosPatchOperations.create().set("/lastAccessed", now.toString()), CosmosMemoryContainers.DOCUMENT);
        }
        catch (CosmosException ex) {
            if (!CosmosMemoryContainers.missingDocument(ex)) {
                throw ex;
            }
        }
    }

    /** The context's propositions, oldest first. */
    private List<Proposition> inContext(ContextId context) {
        try {
            return this.containers
                    .query(this.containers.propositions(), context.value(), CosmosMemoryContainers.DOCUMENT,
                            "SELECT * FROM c WHERE c.kind = 'proposition'")
                    .stream()
                    .map(MemoryDocuments::proposition)
                    .sorted(Comparator.comparing(Proposition::created))
                    .toList();
        }
        catch (CosmosException ex) {
            throw new IllegalStateException("Propositions in context '%s' could not be read".formatted(context), ex);
        }
    }

    private static Map<String, Object> document(Proposition proposition) {
        Map<String, Object> document = MemoryDocuments.proposition(proposition);
        document.put("id", proposition.id().toString());
        document.put("kind", "proposition");
        return document;
    }

    private static Map<String, Object> marker(Proposition proposition) {
        return Map.of("id", markerId(proposition.subject()), "context", proposition.context().value(), "kind",
                "active", "holder", proposition.id().toString());
    }

    static String markerId(String subject) {
        try {
            return "active-" + HexFormat.of()
                    .formatHex(MessageDigest.getInstance("SHA-256").digest(subject.getBytes(StandardCharsets.UTF_8)));
        }
        catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is missing from this JVM", ex);
        }
    }

    private static PartitionKey partition(ContextId context) {
        return new PartitionKey(context.value());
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
}
