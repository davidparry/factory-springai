package com.davidparry.factory.adapter.longterm;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import com.embabel.agent.rag.service.RetrievableIdentifier;
import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.common.core.types.SimilarityResult;
import com.embabel.common.core.types.TextSimilaritySearchRequest;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionQuery;
import com.embabel.dice.proposition.PropositionRepository;
import com.embabel.dice.proposition.PropositionStatus;
import com.embabel.dice.proposition.PropositionStoreType;
import com.embabel.dice.proposition.store.InMemoryPropositionRepository;

/**
 * A DICE proposition repository over a backend that keeps each proposition by its id, filed under
 * its context, with the embedding of its text when there is an embedding model. Queries are DICE's
 * own, run in this process over what the backend returns for the context asked about; vector search
 * compares each candidate's stored embedding with the query's, and embeds a candidate stored
 * without one.
 *
 * <p>A backend failure names the proposition or context that was being read or written and keeps
 * the driver's error as its cause, but never quotes a proposition's text.
 */
public abstract class StoredPropositionRepository implements PropositionRepository {

    private static final int CACHED_EMBEDDINGS = 1024;

    private final EmbeddingService embeddings;

    private final Map<String, float[]> embedded = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, float[]> eldest) {
            return size() > CACHED_EMBEDDINGS;
        }
    });

    /** @param embeddings what propositions are embedded with, or {@code null} to search by their words only */
    protected StoredPropositionRepository(EmbeddingService embeddings) {
        this.embeddings = embeddings;
    }

    /** One proposition as the backend holds it, with the embedding stored beside it or {@code null}. */
    protected record Stored(Proposition proposition, float[] embedding) {

        public Stored {
            Objects.requireNonNull(proposition, "proposition");
        }
    }

    /** Writes {@code proposition} under its id, replacing what that id held; {@code embedding} may be {@code null}. */
    protected abstract void put(Proposition proposition, float[] embedding);

    /** The proposition stored under {@code id}. */
    protected abstract Optional<Stored> get(String id);

    /** Every stored proposition. */
    protected abstract List<Stored> all();

    /** The propositions filed under {@code context}. */
    protected abstract List<Stored> inContext(String context);

    /** Removes the proposition stored under {@code id}, and says whether there was one. */
    protected abstract boolean remove(String id);

    /** How many propositions are stored. */
    protected abstract int size();

    @Override
    public PropositionStoreType getStoreType() {
        return PropositionStoreType.STORED;
    }

    @Override
    public boolean getSupportsVector() {
        return this.embeddings != null;
    }

    @Override
    public String getLuceneSyntaxNotes() {
        return "no lucene support";
    }

    @Override
    public Proposition save(Proposition proposition) {
        Objects.requireNonNull(proposition, "proposition");
        return call("Proposition '%s' in context '%s' could not be written".formatted(proposition.getId(),
                proposition.getContextIdValue()), () -> {
                    put(proposition, embedding(proposition.getText()));
                    return proposition;
                });
    }

    @Override
    public Proposition findById(String id) {
        return call("Proposition '%s' could not be read".formatted(id), () -> get(id))
                .map(Stored::proposition)
                .orElse(null);
    }

    @Override
    public List<Proposition> findAll() {
        return propositions(stored());
    }

    @Override
    public List<Proposition> findByContextIdValue(String contextIdValue) {
        return propositions(stored(contextIdValue));
    }

    @Override
    public List<Proposition> findByEntity(RetrievableIdentifier entityIdentifier) {
        return findAll().stream()
                .filter(proposition -> proposition.getMentions().stream()
                        .anyMatch(mention -> entityIdentifier.getId().equals(mention.getResolvedId())))
                .toList();
    }

    @Override
    public List<Proposition> findByStatus(PropositionStatus status) {
        return findAll().stream().filter(proposition -> proposition.getStatus() == status).toList();
    }

    @Override
    public List<Proposition> findByGrounding(String chunkId) {
        return findAll().stream().filter(proposition -> proposition.getGrounding().contains(chunkId)).toList();
    }

    @Override
    public List<Proposition> findByMinLevel(int minLevel) {
        return findAll().stream().filter(proposition -> proposition.getLevel() >= minLevel).toList();
    }

    @Override
    public boolean delete(String id) {
        return call("Proposition '%s' could not be deleted".formatted(id), () -> remove(id));
    }

    @Override
    public int count() {
        return call("The propositions could not be counted", this::size);
    }

    /** DICE's query, over the propositions of the context it names, or over all when it names none. */
    @Override
    public List<Proposition> query(PropositionQuery query) {
        Objects.requireNonNull(query, "query");
        return view(candidates(query)).query(query);
    }

    @Override
    public List<SimilarityResult<Proposition>> findSimilarWithScores(TextSimilaritySearchRequest request) {
        return similar(request, stored());
    }

    @Override
    public List<SimilarityResult<Proposition>> findSimilarWithScores(TextSimilaritySearchRequest request,
            PropositionQuery query) {
        List<Stored> candidates = candidates(query);
        Set<String> matching = view(candidates)
                .query(query.withOrderBy(PropositionQuery.OrderBy.NONE).withLimit(Integer.MAX_VALUE))
                .stream()
                .map(Proposition::getId)
                .collect(Collectors.toSet());
        return similar(request, candidates.stream().filter(stored -> matching.contains(stored.proposition().getId()))
                .toList());
    }

    private List<SimilarityResult<Proposition>> similar(TextSimilaritySearchRequest request, List<Stored> candidates) {
        if (this.embeddings == null || candidates.isEmpty()) {
            return List.of();
        }
        float[] wanted = embedding(request.getQuery());
        return candidates.stream()
                .map(stored -> SimilarityResult.create(stored.proposition(), cosine(wanted, vector(stored, wanted.length))))
                .filter(result -> result.getScore() >= request.getSimilarityThreshold())
                .sorted(Comparator.comparingDouble((SimilarityResult<Proposition> result) -> result.getScore()).reversed())
                .limit(request.getTopK())
                .toList();
    }

    private List<Stored> candidates(PropositionQuery query) {
        String context = query.getContextIdValue();
        return context == null ? stored() : stored(context);
    }

    private List<Stored> stored() {
        return call("The propositions could not be read", this::all);
    }

    private List<Stored> stored(String context) {
        return call("The propositions of context '%s' could not be read".formatted(context), () -> inContext(context));
    }

    /** {@code stored}'s embedding when it has one of the model's size, or its text's. */
    private float[] vector(Stored stored, int dimensions) {
        float[] embedding = stored.embedding();
        return embedding != null && embedding.length == dimensions ? embedding : embedding(stored.proposition().getText());
    }

    private float[] embedding(String text) {
        if (this.embeddings == null) {
            return null;
        }
        float[] known = this.embedded.get(text);
        if (known != null) {
            return known;
        }
        float[] computed = this.embeddings.embed(text);
        this.embedded.put(text, computed);
        return computed;
    }

    private static List<Proposition> propositions(List<Stored> stored) {
        return stored.stream().map(Stored::proposition).toList();
    }

    /** DICE's in-memory repository holding {@code stored}, whose query is the one every store answers with. */
    private static PropositionRepository view(List<Stored> stored) {
        InMemoryPropositionRepository view = new InMemoryPropositionRepository();
        stored.forEach(each -> view.save(each.proposition()));
        return view;
    }

    static double cosine(float[] a, float[] b) {
        double dot = 0;
        double normA = 0;
        double normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        double denominator = Math.sqrt(normA) * Math.sqrt(normB);
        return denominator == 0 ? 0 : dot / denominator;
    }

    private static <T> T call(String failure, Supplier<T> body) {
        try {
            return body.get();
        }
        catch (IllegalArgumentException ex) {
            throw ex;
        }
        catch (RuntimeException ex) {
            throw new IllegalStateException(failure + " (" + ex.getClass().getSimpleName() + ")", ex);
        }
    }
}
