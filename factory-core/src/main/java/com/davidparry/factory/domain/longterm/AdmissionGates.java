package com.davidparry.factory.domain.longterm;

import java.time.Instant;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Decides what becomes of a proposal, after DICE's propose, gate, persist pipeline: it is not
 * stored, it reinforces an active proposition that says the same, or it is stored and supersedes
 * or contradicts the active propositions it replaces.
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
public final class AdmissionGates {

    /**
     * What {@link AdmissionGates#admit} did with a proposal; {@code UNCHANGED} means it came from
     * entries that are already its evidence.
     */
    public enum Admission {
        REJECTED, UNCHANGED, REINFORCED, SUPERSEDED, CONTRADICTED, ADDED
    }

    /** One rule of admission: what becomes of the proposal under review, or empty to leave it to the next rule. */
    @FunctionalInterface
    interface Gate {

        Optional<Admission> decide(Review review);
    }

    private final PropositionRepository repository;

    private final List<Gate> gates;

    public AdmissionGates(PropositionRepository repository, LongTermSettings settings) {
        this.repository = Objects.requireNonNull(repository, "repository");
        Objects.requireNonNull(settings, "settings");
        this.gates = List.of(
                belowFloor(settings.admissionFloor()),
                sameStatement(Review::sameSubject),
                newStatementOnTheSubject(),
                sameStatement(Review::sameType),
                newAnswerToASimilarQuestion(settings.similarQuestion()));
    }

    public Admission admit(Proposition proposal, Instant now) {
        Review review = new Review(Objects.requireNonNull(proposal, "proposal"), Objects.requireNonNull(now, "now"));
        for (Gate gate : this.gates) {
            Optional<Admission> decided = gate.decide(review);
            if (decided.isPresent()) {
                return decided.get();
            }
        }
        this.repository.save(proposal);
        return Admission.ADDED;
    }

    private static Gate belowFloor(double floor) {
        return review -> review.proposal().confidence() < floor ? Optional.of(Admission.REJECTED) : Optional.empty();
    }

    /** The first of {@code candidates} saying the same absorbs the proposal, unless it already holds those sources. */
    private Gate sameStatement(Function<Review, List<Proposition>> candidates) {
        return review -> candidates.apply(review).stream()
                .filter(existing -> existing.sameStatementAs(review.proposal()))
                .findFirst()
                .map(existing -> {
                    if (existing.sources().containsAll(review.proposal().sources())) {
                        return Admission.UNCHANGED;
                    }
                    this.repository.save(existing.absorbEvidence(review.proposal(), review.now()));
                    return Admission.REINFORCED;
                });
    }

    private Gate newStatementOnTheSubject() {
        return review -> replace(review, review.sameSubject(), PropositionStatus.SUPERSEDED, Admission.SUPERSEDED);
    }

    private Gate newAnswerToASimilarQuestion(double threshold) {
        return review -> {
            if (threshold <= 0) {
                return Optional.empty();
            }
            List<Proposition> similar = review.sameType().stream()
                    .filter(existing -> similarQuestion(existing, review.proposal(), threshold)
                            && !existing.sameStatementAs(review.proposal()))
                    .toList();
            return replace(review, similar, PropositionStatus.CONTRADICTED, Admission.CONTRADICTED);
        };
    }

    /** Marks {@code older} and stores the proposal in their place; nothing to replace leaves it to the next gate. */
    private Optional<Admission> replace(Review review, List<Proposition> older, PropositionStatus status,
            Admission admission) {
        if (older.isEmpty()) {
            return Optional.empty();
        }
        older.forEach(existing -> this.repository.save(existing.withStatus(status)));
        this.repository.save(review.proposal());
        return Optional.of(admission);
    }

    static boolean similarQuestion(Proposition left, Proposition right, double threshold) {
        Set<String> a = Questions.wordsOf(left);
        Set<String> b = Questions.wordsOf(right);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        Set<String> both = new HashSet<>(a);
        both.retainAll(b);
        return (double) both.size() / union.size() >= threshold;
    }

    /** A proposal and the active propositions it is judged against, each read at most once. */
    final class Review {

        private final Proposition proposal;

        private final Instant now;

        private List<Proposition> sameSubject;

        private List<Proposition> sameType;

        private Review(Proposition proposal, Instant now) {
            this.proposal = proposal;
            this.now = now;
        }

        Proposition proposal() {
            return this.proposal;
        }

        Instant now() {
            return this.now;
        }

        List<Proposition> sameSubject() {
            if (this.sameSubject == null) {
                this.sameSubject = AdmissionGates.this.repository
                        .findBySubject(this.proposal.context(), this.proposal.subject()).stream()
                        .filter(existing -> existing.status() == PropositionStatus.ACTIVE)
                        .toList();
            }
            return this.sameSubject;
        }

        List<Proposition> sameType() {
            if (this.sameType == null) {
                this.sameType = AdmissionGates.this.repository.query(PropositionQuery.forContext(this.proposal.context())
                        .withTypes(EnumSet.of(this.proposal.type()))
                        .withStatuses(EnumSet.of(PropositionStatus.ACTIVE))
                        .withLimit(Integer.MAX_VALUE), this.now);
            }
            return this.sameType;
        }
    }
}
