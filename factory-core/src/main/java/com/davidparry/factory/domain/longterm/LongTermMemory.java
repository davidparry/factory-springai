package com.davidparry.factory.domain.longterm;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.davidparry.factory.domain.memory.ContextId;

/**
 * What agents read from long-term memory: the propositions a reference puts in the prompt up front,
 * and searches within its scope. A search marks what it returns as accessed, and {@link #shown}
 * marks the propositions a prompt included.
 */
public final class LongTermMemory {

    private final PropositionRepository repository;

    private final Clock clock;

    private final LongTermSettings settings;

    public LongTermMemory(PropositionRepository repository, Clock clock, LongTermSettings settings) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    /** Eager propositions from each context, each once, in the reference's order within a context. */
    public List<Proposition> eager(LongTermReference reference, List<ContextId> contexts) {
        if (reference == null || reference.eagerLimit() == 0 || contexts.isEmpty()) {
            return List.of();
        }
        Instant now = this.clock.instant();
        Map<UUID, Proposition> chosen = new LinkedHashMap<>();
        for (ContextId context : contexts) {
            this.repository.query(reference.eager(context), now).forEach(p -> chosen.putIfAbsent(p.id(), p));
        }
        return List.copyOf(chosen.values());
    }

    /** Marks these propositions as accessed now: a model was shown them. */
    public void shown(List<UUID> propositionIds) {
        if (!propositionIds.isEmpty()) {
            this.repository.touchAccessed(List.copyOf(propositionIds), this.clock.instant());
        }
    }

    public double effectiveConfidence(Proposition proposition) {
        return proposition.effectiveConfidence(this.clock.instant());
    }

    /** Propositions within the reference's scope that mention the text, across the contexts. */
    public List<Proposition> search(LongTermReference reference, List<ContextId> contexts, String text) {
        Instant now = this.clock.instant();
        Map<UUID, Proposition> found = new LinkedHashMap<>();
        for (ContextId context : contexts) {
            PropositionQuery scope = reference.scope(context);
            PropositionQuery narrowed = scope.narrowedBy(PropositionQuery.forContext(context)
                    .withTypes(scope.types())
                    .withText(text)
                    .withLimit(this.settings.searchLimit()));
            this.repository.query(narrowed, now).forEach(p -> found.putIfAbsent(p.id(), p));
        }
        List<Proposition> results = found.values().stream().limit(this.settings.searchLimit()).toList();
        this.repository.touchAccessed(results.stream().map(Proposition::id).toList(), now);
        return results;
    }
}
