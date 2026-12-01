package com.davidparry.factory.domain.longterm;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.davidparry.factory.domain.memory.ContextId;

/**
 * Keeps propositions, after DICE's {@code PropositionRepository}. Queries and subject lookups are
 * scoped to one context, and a proposition keeps the board entries it was drawn from, in order;
 * nothing is ever deleted, only moved out of {@link PropositionStatus#ACTIVE}.
 */
public interface PropositionRepository {

    /**
     * Stores a new proposition, one whose id is null, under a fresh GUID, or replaces the stored
     * one with the same id. Only the repository assigns ids, so any other id is refused with an
     * {@link IllegalStateException}. A context holds one ACTIVE
     * proposition per subject: saving a second is refused the same way, so the older one has to be
     * moved out of ACTIVE first.
     */
    Proposition save(Proposition proposition);

    /** The proposition with this id, whatever its context, or empty when there is none. */
    Optional<Proposition> findById(UUID id);

    /** Matching propositions in the query's order, at most its limit. */
    List<Proposition> query(PropositionQuery query, Instant now);

    /** Propositions in the context about the subject, whatever their status, oldest first. */
    List<Proposition> findBySubject(ContextId context, String subject);

    /**
     * Records that these propositions were just put in front of a model: their last access becomes
     * {@code now}, and their content and revision time stay as they are. Unknown ids are ignored.
     */
    void touchAccessed(Collection<UUID> ids, Instant now);
}
