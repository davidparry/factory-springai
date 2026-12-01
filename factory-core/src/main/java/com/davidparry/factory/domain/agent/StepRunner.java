package com.davidparry.factory.domain.agent;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Runs one step until it succeeds or its {@link RetryPolicy} says stop. Each failure is classified,
 * reported to the {@link AttemptListener}, and then either retried or turned into the step's
 * outcome. A resumed step passes its {@link StepHistory} so counts carry on where they stopped.
 *
 * <p>A step's {@link StepOptions} can carry try limits from its pack's {@code tries} rules. A
 * failure a limit counts is left out of the retry policy: the step keeps trying until a limit is
 * reached, then pauses for a person.
 */
public final class StepRunner {

    /** Reasons that mean a budget stopped the step, not the step itself. */
    static final Set<ReasonCode> BUDGET_REASONS = EnumSet.of(ReasonCode.TOKEN_BUDGET, ReasonCode.COST_BUDGET,
            ReasonCode.STEP_DEADLINE, ReasonCode.RUN_DEADLINE, ReasonCode.STEP_LIMIT);

    private final FailureClassifier classifier;

    private final RetryPolicy policy;

    private final Clock clock;

    private final Sleeper sleeper;

    public StepRunner(FailureClassifier classifier, RetryPolicy policy, Clock clock, Sleeper sleeper) {
        this.classifier = Objects.requireNonNull(classifier, "classifier");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.sleeper = Objects.requireNonNull(sleeper, "sleeper");
    }

    public RetryPolicy policy() {
        return this.policy;
    }

    /**
     * Runs attempts at {@code step}, carrying on from {@code history}, until one returns a value or
     * the policy stops the step.
     */
    public <O> StepOutcome<O> run(StepKey step, StepHistory history, Function<AttemptContext, O> attempt,
            AttemptListener listener) {
        return run(step, history, attempt, listener, StepOptions.none());
    }

    /**
     * Runs attempts at {@code step} as {@link #run(StepKey, StepHistory, Function, AttemptListener)}
     * does, within the step's own try limits, with the options' note on its first attempt.
     */
    public <O> StepOutcome<O> run(StepKey step, StepHistory history, Function<AttemptContext, O> attempt,
            AttemptListener listener, StepOptions options) {
        Objects.requireNonNull(step, "step");
        Objects.requireNonNull(history, "history");
        Objects.requireNonNull(options, "options");
        Instant deadline = this.clock.instant().plus(this.policy.stepDeadline());
        int number = history.attempts();
        int consecutive = history.consecutiveFailures();
        Map<String, Integer> spent = new HashMap<>(history.retriesUsed());
        AttemptReport previous = history.lastReport();
        String note = options.note();
        if (history.lastFailure() != null) {
            StepFailure last = history.lastFailure();
            Optional<StepOutcome<O>> stop = verdict(last, consecutive, spent, number, options);
            if (stop.isPresent()) {
                return stop.get();
            }
            note = RetryNotes.forFailure(last);
        }
        while (true) {
            if (!this.clock.instant().isBefore(deadline)) {
                return new StepOutcome.Terminated<>(deadlineReached(), number);
            }
            number++;
            AttemptContext context = new AttemptContext(step, number, note,
                    previous == null ? null : previous.selection(), previous == null ? null : previous.fingerprint(),
                    new AttemptReport());
            StepFailure failure;
            try {
                O value = attempt.apply(context);
                if (value != null) {
                    listener.succeeded(context);
                    return new StepOutcome.Succeeded<>(value, number);
                }
                failure = new StepFailure.Semantic(ReasonCode.EMPTY_OUTPUT, "the step produced nothing");
            }
            catch (RuntimeException ex) {
                failure = this.classifier.classify(ex);
            }
            listener.failed(context, failure);
            consecutive++;
            int used = spent.merge(failure.kind(), 1, Integer::sum);
            Optional<StepOutcome<O>> stop = verdict(failure, consecutive, spent, number, options);
            if (stop.isPresent()) {
                return stop.get();
            }
            Duration pause = this.policy.backoffBefore(failure, used);
            if (!this.clock.instant().plus(pause).isBefore(deadline)) {
                return new StepOutcome.Terminated<>(deadlineReached(), number);
            }
            this.sleeper.sleep(pause);
            note = RetryNotes.forFailure(failure);
            previous = context.report();
        }
    }

    /**
     * Whether the step stops after {@code failure}. A fatal failure always stops it. A failure a try
     * limit counts stops it only at that limit; any other is held to the retry policy, counting only
     * the failures in a row that no try limit counts.
     */
    private <O> Optional<StepOutcome<O>> verdict(StepFailure failure, int consecutive, Map<String, Integer> spent,
            int attempts, StepOptions options) {
        if (failure instanceof StepFailure.Fatal fatal) {
            return Optional.of(BUDGET_REASONS.stream().anyMatch(fatal::is) ? new StepOutcome.Terminated<>(failure, attempts)
                    : new StepOutcome.Failed<>(failure, attempts));
        }
        if (options.counts(failure)) {
            return options.tryLimits().stream()
                    .filter(limit -> limit.counts(failure) && limit.counted(spent) >= limit.tries())
                    .findFirst()
                    .map(limit -> new StepOutcome.Paused<>(failure, attempts, limit.rule()));
        }
        if (consecutive - options.counted(spent) >= this.policy.maxConsecutiveFailures()) {
            return Optional.of(new StepOutcome.Escalated<>(failure, attempts));
        }
        if (spent.getOrDefault(failure.kind(), 0) > this.policy.retriesFor(failure)) {
            return Optional.of(new StepOutcome.Failed<>(failure, attempts));
        }
        return Optional.empty();
    }

    private StepFailure deadlineReached() {
        return new StepFailure.Fatal(ReasonCode.STEP_DEADLINE,
                "the step ran past its %s deadline".formatted(this.policy.stepDeadline()));
    }
}
