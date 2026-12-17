package com.davidparry.factory.domain.longterm;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;

import com.davidparry.factory.domain.memory.Questions;

/**
 * Admission after DICE's propose, gate, persist pipeline: a proposal is not stored, it reinforces an
 * active proposition that says the same, or it is stored and supersedes or contradicts the active
 * propositions it replaces. Authority plays no part, and the subject is taken as it is written.
 *
 * <p>The gates are asked in this order and the first to decide settles it:
 *
 * <ol>
 * <li>below the confidence floor: not stored;</li>
 * <li>the same statement as an active one on the same subject: that one absorbs it as evidence,
 * unless it already holds the same sources, so promoting a run twice counts once;</li>
 * <li>a different statement on the same subject: the active one is superseded, the proposal stored;</li>
 * <li>the same statement as an active one of the same type on another subject: that one absorbs it;</li>
 * <li>a different answer to a similar question of the same type: the older one is contradicted.</li>
 * </ol>
 *
 * A proposal none of them decides is stored.
 */
public final class GateAdmissionPolicy implements AdmissionPolicy {

    /** One rule of admission: what becomes of the proposal under review, or empty to leave it to the next rule. */
    @FunctionalInterface
    private interface Gate {

        Optional<Decision> decide(Proposition proposal, Holdings holdings, Instant now);
    }

    private final List<Gate> gates;

    public GateAdmissionPolicy(LongTermSettings settings) {
        Objects.requireNonNull(settings, "settings");
        this.gates = List.of(
                belowFloor(settings.admissionFloor()),
                sameStatement(GateAdmissionPolicy::activeOnSubject),
                newStatementOnTheSubject(),
                sameStatement(GateAdmissionPolicy::activeOfType),
                newAnswerToASimilarQuestion(settings.similarQuestion()));
    }

    @Override
    public Decision decide(Proposition proposal, Holdings holdings, Instant now) {
        Objects.requireNonNull(proposal, "proposal");
        for (Gate gate : this.gates) {
            Optional<Decision> decided = gate.decide(proposal, holdings, now);
            if (decided.isPresent()) {
                return decided.get();
            }
        }
        return Decision.of(Admission.ADDED, proposal);
    }

    private static Gate belowFloor(double floor) {
        return (proposal, holdings, now) -> proposal.confidence() < floor ? Optional.of(Decision.of(Admission.REJECTED))
                : Optional.empty();
    }

    /** The first of {@code candidates} saying the same absorbs the proposal, unless it already holds those sources. */
    private static Gate sameStatement(BiFunction<Proposition, Holdings, List<Proposition>> candidates) {
        return (proposal, holdings, now) -> candidates.apply(proposal, holdings).stream()
                .filter(existing -> existing.sameStatementAs(proposal))
                .findFirst()
                .map(existing -> existing.sources().containsAll(proposal.sources()) ? Decision.of(Admission.UNCHANGED)
                        : Decision.of(Admission.REINFORCED, existing.absorbEvidence(proposal, now)));
    }

    private static Gate newStatementOnTheSubject() {
        return (proposal, holdings, now) -> replace(proposal, activeOnSubject(proposal, holdings),
                PropositionStatus.SUPERSEDED, Admission.SUPERSEDED);
    }

    private static Gate newAnswerToASimilarQuestion(double threshold) {
        return (proposal, holdings, now) -> {
            if (threshold <= 0) {
                return Optional.empty();
            }
            List<Proposition> similar = holdings.active(proposal.type()).stream()
                    .filter(existing -> similarQuestion(existing, proposal, threshold))
                    .toList();
            return replace(proposal, similar, PropositionStatus.CONTRADICTED, Admission.CONTRADICTED);
        };
    }

    /** Marks {@code older} and stores the proposal in their place; nothing to replace leaves it to the next gate. */
    private static Optional<Decision> replace(Proposition proposal, List<Proposition> older, PropositionStatus status,
            Admission admission) {
        if (older.isEmpty()) {
            return Optional.empty();
        }
        List<Proposition> writes = new ArrayList<>();
        older.forEach(existing -> writes.add(existing.withStatus(status)));
        writes.add(proposal);
        return Optional.of(new Decision(admission, writes));
    }

    static boolean similarQuestion(Proposition left, Proposition right, double threshold) {
        Set<String> a = wordsOf(left);
        Set<String> b = wordsOf(right);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        Set<String> both = new HashSet<>(a);
        both.retainAll(b);
        return (double) both.size() / union.size() >= threshold;
    }

    private static Set<String> wordsOf(Proposition proposition) {
        return Questions.wordsOf(Questions.of(proposition.subject(), proposition.text()));
    }

    private static List<Proposition> activeOnSubject(Proposition proposal, Holdings holdings) {
        return holdings.onSubject(proposal.subject()).stream()
                .filter(existing -> existing.status() == PropositionStatus.ACTIVE)
                .toList();
    }

    private static List<Proposition> activeOfType(Proposition proposal, Holdings holdings) {
        return holdings.active(proposal.type());
    }
}
