package com.davidparry.factory.domain.longterm;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Admission by {@link FactKey} and {@link Authority}. A proposal is judged only against what its
 * context holds under the same key, and is stored under the key's canonical subject:
 *
 * <ol>
 * <li>below the confidence floor, or about no entity: not stored;</li>
 * <li>the same statement as the active one: corroborates it, unless it brings no source the active
 * one lacks, and only a new origin group counts as independent evidence;</li>
 * <li>a different statement with at least the active one's authority: the active one is superseded
 * and stops holding, and the proposal is stored;</li>
 * <li>a different statement with less authority: stored as CONTESTED beside the active one, which
 * stays; the same statement proposed again corroborates the contested one;</li>
 * <li>nothing active under the key: stored.</li>
 * </ol>
 *
 * A statement that is stored as active settles the contested ones that say the same, which are
 * superseded. Statements under different keys never decide each other, so record retention and
 * invoice retention are two facts however alike their questions are. Pinning gives no authority.
 */
public final class FactAdmissionPolicy implements AdmissionPolicy {

    private final double floor;

    public FactAdmissionPolicy(LongTermSettings settings) {
        this.floor = Objects.requireNonNull(settings, "settings").admissionFloor();
    }

    @Override
    public Decision decide(Proposition proposal, Holdings holdings, Instant now) {
        Objects.requireNonNull(proposal, "proposal");
        if (proposal.confidence() < this.floor) {
            return Decision.of(Admission.REJECTED);
        }
        String subject;
        try {
            subject = proposal.key().subject();
        }
        catch (IllegalArgumentException noEntity) {
            return Decision.of(Admission.REJECTED);
        }
        Proposition candidate = subject.equals(proposal.subject()) ? proposal : proposal.withSubject(subject);
        List<Proposition> held = holdings.onSubject(subject);
        Optional<Proposition> active = held.stream()
                .filter(existing -> existing.status() == PropositionStatus.ACTIVE)
                .findFirst();
        if (active.isEmpty()) {
            return stored(Admission.ADDED, List.of(), held, candidate, now);
        }
        Proposition current = active.get();
        if (current.sameStatementAs(candidate)) {
            return corroborated(current, candidate, now, Admission.REINFORCED);
        }
        if (candidate.authority().atLeast(current.authority())) {
            return stored(Admission.SUPERSEDED, List.of(current.retired(PropositionStatus.SUPERSEDED, now)), held,
                    candidate, now);
        }
        return held.stream()
                .filter(existing -> existing.status() == PropositionStatus.CONTESTED)
                .filter(existing -> existing.sameStatementAs(candidate))
                .findFirst()
                .map(contested -> corroborated(contested, candidate, now, Admission.CONTESTED))
                .orElseGet(() -> Decision.of(Admission.CONTESTED, candidate.withStatus(PropositionStatus.CONTESTED)));
    }

    private static Decision corroborated(Proposition held, Proposition evidence, Instant now, Admission admission) {
        if (held.sources().containsAll(evidence.sources())) {
            return Decision.of(Admission.UNCHANGED);
        }
        return Decision.of(admission, held.corroborate(evidence, now));
    }

    /** {@code retired}, then the contested statements the candidate settles, then the candidate. */
    private static Decision stored(Admission admission, List<Proposition> retired, List<Proposition> held,
            Proposition candidate, Instant now) {
        List<Proposition> writes = new ArrayList<>(retired);
        held.stream()
                .filter(existing -> existing.status() == PropositionStatus.CONTESTED)
                .filter(existing -> existing.sameStatementAs(candidate))
                .forEach(settled -> writes.add(settled.retired(PropositionStatus.SUPERSEDED, now)));
        writes.add(candidate);
        return new Decision(admission, writes);
    }
}
