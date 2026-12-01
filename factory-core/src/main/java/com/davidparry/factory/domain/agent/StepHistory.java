package com.davidparry.factory.domain.agent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What earlier attempts at a step left behind, so a resumed step keeps its counts instead of
 * starting its retries over.
 *
 * @param attempts attempts made so far
 * @param consecutiveFailures failures since the last success
 * @param retriesUsed retries already spent per failure kind ({@link StepFailure#kind()})
 * @param lastFailure the most recent failure, or {@code null}
 * @param lastReport what the most recent attempt chose, or {@code null}
 */
public record StepHistory(int attempts, int consecutiveFailures, Map<String, Integer> retriesUsed,
        StepFailure lastFailure, AttemptReport lastReport) {

    public StepHistory {
        if (attempts < 0 || consecutiveFailures < 0 || consecutiveFailures > attempts) {
            throw new IllegalArgumentException("A step history needs 0 <= failures <= attempts");
        }
        retriesUsed = retriesUsed == null ? Map.of() : Map.copyOf(retriesUsed);
    }

    public static StepHistory empty() {
        return new StepHistory(0, 0, Map.of(), null, null);
    }

    /** Counts from a step's stored attempts, oldest first. Failures before a success no longer count. */
    public static StepHistory of(List<StepAttempt> attempts) {
        int consecutive = 0;
        Map<String, Integer> used = new HashMap<>();
        StepFailure last = null;
        AttemptReport report = null;
        for (StepAttempt attempt : attempts) {
            if (attempt.succeeded()) {
                consecutive = 0;
                used.clear();
                last = null;
            }
            else {
                consecutive++;
                used.merge(attempt.failureKind(), 1, Integer::sum);
                last = attempt.failure();
            }
            report = attempt.report();
        }
        return new StepHistory(attempts.size(), consecutive, used, last, report);
    }

    /**
     * Counts from the attempts made since a person sent the step back, oldest first, numbering on
     * after the {@code earlier} attempts made before: the step starts its counts over.
     */
    public static StepHistory since(List<StepAttempt> attempts, int earlier) {
        if (earlier < 0) {
            throw new IllegalArgumentException("Earlier attempts cannot be negative");
        }
        StepHistory counts = of(attempts);
        return new StepHistory(earlier + counts.attempts(), counts.consecutiveFailures(), counts.retriesUsed(),
                counts.lastFailure(), counts.lastReport());
    }
}
