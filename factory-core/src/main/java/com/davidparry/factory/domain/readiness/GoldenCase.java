package com.davidparry.factory.domain.readiness;

import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

/**
 * One saved readiness case: requirements text with the status a verdict on it must have and the
 * acceptance criteria it must cite. It does not call a model and it does not load files. The
 * golden set is a test first; the running factory replays it as its canary, which
 * {@code factory.canary.enabled} turns on everywhere but the local profile. A verdict satisfies a
 * case when its status matches and its citations include the case's ids, either alone or followed
 * by a colon and the criterion text. A verdict that cites more, or cites the right criteria for a
 * wrong reason, still passes.
 */
public record GoldenCase(String name, String requirements, ReadinessStatus status, List<String> requiredCitations) {

    private static final Pattern CRITERION = Pattern.compile("\\bAC-(\\d{1,9})\\b");

    public GoldenCase {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A golden case needs a name");
        }
        Objects.requireNonNull(requirements, "requirements");
        Objects.requireNonNull(status, "status");
        requiredCitations = requiredCitations == null ? List.of() : List.copyOf(requiredCitations);
    }

    /** Whether {@code verdict} has this case's status and cites every required acceptance criterion. */
    public boolean satisfiedBy(ReadinessVerdict verdict) {
        if (verdict == null || verdict.status() != this.status) {
            return false;
        }
        return this.requiredCitations.stream().allMatch(id -> verdict.criteriaChecklist().stream()
                .anyMatch(citation -> citation.equals(id) || citation.startsWith(id + ":")));
    }

    /**
     * This case with each acceptance criterion id {@code AC-n}, in its requirements and in the
     * citations it requires, moved to {@code AC-(n + offset)}: the same case, under ids a model has
     * not seen with it, so a verdict has to cite what it read.
     */
    public GoldenCase renumbered(int offset) {
        if (offset <= 0) {
            throw new IllegalArgumentException("A variant moves the ids up, so its offset is positive, not " + offset);
        }
        UnaryOperator<String> move = text -> CRITERION.matcher(text)
                .replaceAll(id -> "AC-" + (Long.parseLong(id.group(1)) + offset));
        return new GoldenCase(this.name + "-renumbered-" + offset, move.apply(this.requirements), this.status,
                this.requiredCitations.stream().map(move).toList());
    }
}
