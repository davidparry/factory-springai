package com.davidparry.factory.domain.run;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * What a run may use before it is stopped: distinct steps, tokens over every attempt, wall time
 * from its first start, readiness rounds before it escalates, and design review and architecture
 * review rounds before a person decides. It also caps the questions a run waiting for answers asks in
 * one round, and names the board slices copied into the run's memory contexts when it completes.
 *
 * @param maxSteps distinct steps a run may start
 * @param maxTokens prompt and completion tokens over every attempt of every step
 * @param maxDuration wall time from the run's first start
 * @param maxClarificationRounds readiness rounds before a run that still needs answers escalates
 * @param maxQuestions questions the notice of a run waiting for answers asks in one round
 * @param promoteSlices board slices copied into the run's memory contexts when it completes
 * @param maxReviewRounds separate caps on test review rounds and on delivery attempts; a final test
 *     review can ask a person, but delivery cannot waive a failed decision, build or architecture review
 * @param maxDesignReviewRounds design review rounds; a review on the last one that still asks for
 *     changes goes to a person instead of sending the components or the task plan back again
 */
public record RunLimits(int maxSteps, long maxTokens, Duration maxDuration, int maxClarificationRounds,
        int maxQuestions, List<String> promoteSlices, int maxReviewRounds, int maxDesignReviewRounds) {

    /** The architecture review rounds a run gets when its limits leave them out: one send-back. */
    public static final int REVIEW_ROUNDS = 2;

    /** The design review rounds a run gets when its limits leave them out: one send-back. */
    public static final int DESIGN_REVIEW_ROUNDS = 2;

    public RunLimits {
        if (maxSteps < 1 || maxTokens < 1 || maxClarificationRounds < 1 || maxQuestions < 1 || maxReviewRounds < 1
                || maxDesignReviewRounds < 1) {
            throw new IllegalArgumentException("Run limits must allow at least one step, token, round and question");
        }
        Objects.requireNonNull(maxDuration, "maxDuration");
        if (maxDuration.isNegative() || maxDuration.isZero()) {
            throw new IllegalArgumentException("A run needs a positive maximum duration");
        }
        promoteSlices = promoteSlices == null ? List.of() : List.copyOf(promoteSlices);
    }

    /** The same limits with {@value #DESIGN_REVIEW_ROUNDS} design review rounds. */
    public RunLimits(int maxSteps, long maxTokens, Duration maxDuration, int maxClarificationRounds,
            int maxQuestions, List<String> promoteSlices, int maxReviewRounds) {
        this(maxSteps, maxTokens, maxDuration, maxClarificationRounds, maxQuestions, promoteSlices, maxReviewRounds,
                DESIGN_REVIEW_ROUNDS);
    }

    /** The same limits with {@value #REVIEW_ROUNDS} architecture review and {@value #DESIGN_REVIEW_ROUNDS} design review rounds. */
    public RunLimits(int maxSteps, long maxTokens, Duration maxDuration, int maxClarificationRounds,
            int maxQuestions, List<String> promoteSlices) {
        this(maxSteps, maxTokens, maxDuration, maxClarificationRounds, maxQuestions, promoteSlices, REVIEW_ROUNDS);
    }

    /**
     * The limits any {@code factory.runs} setting left out falls back to: 40 steps, 1_200_000 tokens,
     * 30 minutes, 3 clarification rounds, 5 questions a round, {@code prior-qa} promoted to the run's
     * contexts, 2 architecture review rounds and 2 design review rounds.
     */
    public static RunLimits defaults() {
        return new RunLimits(40, 1_200_000, Duration.ofMinutes(30), 3, 5, List.of("prior-qa"), REVIEW_ROUNDS,
                DESIGN_REVIEW_ROUNDS);
    }
}
