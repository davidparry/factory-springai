package com.davidparry.factory.adapter.pass;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.embabel.agent.core.AgentProcess;
import com.embabel.agent.core.EarlyTermination;
import com.embabel.agent.core.Usage;
import com.embabel.agent.core.hitl.Awaitable;

import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;

/**
 * Reads where a run stands from its Embabel process. A process that reached a goal reports the
 * goal's {@link Outcome}; one waiting reports what it waits for; one a policy terminated reports the
 * limit, and one that got stuck escalates, because a person has to step in.
 */
public final class RunStates {

    static final String AWAITING_ANSWERS = "awaiting-answers";

    static final String NO_NEXT_STEP = "no-next-step";

    private final Clock clock;

    public RunStates(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Where {@code process} stands now. */
    public RunState of(AgentProcess process) {
        RunStart start = process.last(RunStart.class);
        long started = start == null ? this.clock.millis() : start.startedAtMillis();
        List<StepAttempt> attempts = process.objectsOfType(StepAttempt.class);
        String step = attempts.isEmpty() ? null : attempts.getLast().step();
        RunStatus status;
        String reason;
        switch (process.getStatus()) {
            case NOT_STARTED, RUNNING -> {
                status = RunStatus.RUNNING;
                reason = null;
            }
            case WAITING, PAUSED -> {
                status = RunStatus.WAITING;
                Optional<HumanRequest> request = waitingRequest(process);
                reason = request.map(HumanRequest::waitingReason).orElse(AWAITING_ANSWERS);
                step = request.map(HumanRequest::step).orElse(step);
            }
            case COMPLETED -> {
                Outcome outcome = process.last(Outcome.class);
                status = outcome == null ? RunStatus.COMPLETED : outcome.status();
                reason = outcome == null || outcome.reason().isEmpty() ? null : outcome.reason();
            }
            case STUCK -> {
                status = RunStatus.ESCALATED;
                reason = NO_NEXT_STEP;
            }
            case KILLED -> {
                status = RunStatus.TERMINATED;
                reason = ReasonCode.KILL_SWITCH.code();
            }
            case TERMINATED -> {
                status = RunStatus.TERMINATED;
                reason = terminated(process.getFailureInfo());
            }
            case FAILED -> {
                status = RunStatus.FAILED;
                reason = process.getFailureInfo() instanceof Throwable error ? StepFailures.classify(error).reason()
                        : ReasonCode.UNEXPECTED.code();
            }
            default -> throw new IllegalStateException("Unknown process status " + process.getStatus());
        }
        long steps = attempts.stream().map(StepAttempt::step).distinct().count();
        return new RunState(status, reason, step, start == null ? List.of() : start.contexts(), started,
                Math.max(started, this.clock.millis()), tokens(process), (int) steps);
    }

    /** {@code process}'s state, as a call that drove it returns it. */
    public RunResult result(AgentProcess process) {
        RunState state = of(process);
        return new RunResult(state, state.stepsRun());
    }

    /** What a waiting {@code process} waits on: the newest awaitable it has not had an answer for. */
    static Optional<Awaitable<?, ?>> waitingOn(AgentProcess process) {
        Awaitable<?, ?> newest = null;
        for (Object entry : process.getObjects()) {
            if (entry instanceof Awaitable<?, ?> awaitable) {
                newest = awaitable;
            }
        }
        return Optional.ofNullable(newest);
    }

    /** The person's request a waiting {@code process} is held at, if it waits on one. */
    static Optional<HumanRequest> waitingRequest(AgentProcess process) {
        return waitingOn(process)
                .filter(PersonRequest.class::isInstance)
                .map(awaitable -> (String) awaitable.getPayload())
                .flatMap(id -> process.objectsOfType(HumanRequest.class).stream()
                        .filter(request -> request.id().equals(id))
                        .findFirst());
    }

    private static String terminated(Object failure) {
        return failure instanceof EarlyTermination termination ? stopReason(termination)
                : ReasonCode.STEP_LIMIT.code();
    }

    /** The reason code of the limit that stopped a run: Embabel's own budget policies, or the factory's. */
    public static String stopReason(EarlyTermination termination) {
        String policy = termination.getPolicy().getName();
        return switch (policy) {
            case "MaxActionsEarlyTerminationPolicy" -> ReasonCode.STEP_LIMIT.code();
            case "MaxTokensEarlyTerminationPolicy" -> ReasonCode.TOKEN_BUDGET.code();
            case "MaxCostEarlyTerminationPolicy" -> ReasonCode.COST_BUDGET.code();
            default -> ReasonCode.of(policy).map(ReasonCode::code).orElse(policy);
        };
    }

    private static long tokens(AgentProcess process) {
        Usage usage = process.usage();
        Integer total = usage == null ? null : usage.getTotalTokens();
        return total == null ? 0 : total;
    }
}
