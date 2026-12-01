package com.davidparry.factory.adapter.memory;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.memory.ContextId;

/** Propositions in this JVM's memory; they do not survive a restart. Each save assigns a new GUID. */
public final class InMemoryPropositionRepository implements PropositionRepository {

    private final Map<UUID, Proposition> propositions = new LinkedHashMap<>();

    @Override
    public synchronized Proposition save(Proposition proposition) {
        Objects.requireNonNull(proposition, "proposition");
        if (proposition.id() != null && !this.propositions.containsKey(proposition.id())) {
            throw new IllegalStateException("Proposition %s is not stored".formatted(proposition.id()));
        }
        if (proposition.status() == PropositionStatus.ACTIVE && this.propositions.values().stream()
                .anyMatch(held -> held.id() != proposition.id() && held.status() == PropositionStatus.ACTIVE
                        && held.context().equals(proposition.context())
                        && held.subject().equals(proposition.subject()))) {
            throw new IllegalStateException("Context '%s' already holds an active proposition on that subject"
                    .formatted(proposition.context()));
        }
        Proposition stored = proposition.id() == null ? proposition.withId(UUID.randomUUID()) : proposition;
        this.propositions.put(stored.id(), stored);
        return stored;
    }

    @Override
    public synchronized Optional<Proposition> findById(UUID id) {
        return Optional.ofNullable(this.propositions.get(id));
    }

    @Override
    public synchronized List<Proposition> query(PropositionQuery query, Instant now) {
        Objects.requireNonNull(query, "query");
        return query.select(List.copyOf(this.propositions.values()), now);
    }

    @Override
    public synchronized List<Proposition> findBySubject(ContextId context, String subject) {
        return this.propositions.values().stream()
                .filter(p -> p.context().equals(context) && p.subject().equals(subject))
                .toList();
    }

    @Override
    public synchronized void touchAccessed(Collection<UUID> ids, Instant now) {
        for (UUID id : ids) {
            Proposition stored = this.propositions.get(id);
            if (stored != null) {
                this.propositions.put(id, stored.accessed(now));
            }
        }
    }
}
