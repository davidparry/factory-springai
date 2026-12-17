package com.davidparry.factory.domain.longterm;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Decides what becomes of a proposal from what its context already holds, without writing
 * anything: the {@link Decision} lists the propositions to save, in the order they must be saved,
 * and {@link MemoryAdmissionService} saves them while the context is locked.
 */
public interface AdmissionPolicy {

    Decision decide(Proposition proposal, Holdings holdings, Instant now);

    /** What the proposal's context holds, read when a policy first asks for it. */
    interface Holdings {

        /** Every proposition under {@code subject}, whatever its status, oldest first. */
        List<Proposition> onSubject(String subject);

        /** The active propositions of {@code type}. */
        List<Proposition> active(KnowledgeType type);
    }

    /**
     * What became of a proposal, and what to save for it: a proposition leaving
     * {@link PropositionStatus#ACTIVE} comes before the one that takes its subject.
     */
    record Decision(Admission admission, List<Proposition> writes) {

        public Decision {
            Objects.requireNonNull(admission, "admission");
            writes = List.copyOf(writes);
        }

        static Decision of(Admission admission, Proposition... writes) {
            return new Decision(admission, List.of(writes));
        }
    }
}
