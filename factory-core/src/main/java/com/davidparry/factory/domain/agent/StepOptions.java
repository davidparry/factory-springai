package com.davidparry.factory.domain.agent;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What a run adds to one step beyond the retry policy: the step's own try limits, and a person's note
 * for its first attempt after they sent it back.
 *
 * @param tryLimits the pack's {@code tries} rules, in pack order
 * @param note the retry note of the first attempt, or {@code null}
 */
public record StepOptions(List<TryLimit> tryLimits, String note) {

    public StepOptions {
        tryLimits = tryLimits == null ? List.of() : List.copyOf(tryLimits);
        note = note == null || note.isBlank() ? null : note.strip();
    }

    /** No try limits and no note: the retry policy alone decides. */
    public static StepOptions none() {
        return new StepOptions(List.of(), null);
    }

    /** Whether a try limit counts {@code failure}, which takes it out of the global retry settings. */
    boolean counts(StepFailure failure) {
        return this.tryLimits.stream().anyMatch(limit -> limit.counts(failure));
    }

    /** Failures among {@code spent} that some try limit counts. */
    int counted(Map<String, Integer> spent) {
        Set<String> kinds = this.tryLimits.stream().flatMap(limit -> limit.kinds().stream())
                .collect(Collectors.toSet());
        return kinds.stream().mapToInt(kind -> spent.getOrDefault(kind, 0)).sum();
    }
}
