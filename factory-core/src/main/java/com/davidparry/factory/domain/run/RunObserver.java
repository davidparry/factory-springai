package com.davidparry.factory.domain.run;

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepOutcome;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * Hears how a run's steps and status move, what its prompt screen decides and when a guardrail
 * stops it, for metrics and traces. The {@code observe} methods wrap the work itself, so an
 * observer can see everything done inside it, model and tool calls included, as part of the run and
 * the step.
 */
public interface RunObserver {

    /** The outcome of a screen that let every text through. */
    String ALLOWED = "allowed";

    /** One pass of the run on {@code work}, from when the driver takes it up until it returns. */
    default RunResult observeRun(WorkId work, Supplier<RunResult> pass) {
        return pass.get();
    }

    /** Every attempt at one step of a run. */
    default <O> StepOutcome<O> observeStep(AgentId agent, Supplier<StepOutcome<O>> attempts) {
        return attempts.get();
    }

    /**
     * One attempt at a step ended.
     *
     * @param outcome {@code succeeded}, or the failure's kind: {@code transient}, {@code conflict},
     *        {@code semantic} or {@code fatal}
     */
    default void stepAttempted(AgentId agent, String outcome) {
    }

    /**
     * The run's status was recorded on the board: RUNNING when a pass takes the run up, then the
     * status the pass stops in.
     */
    default void runStatusChanged(RunStatus status) {
    }

    /**
     * A guardrail stopped the run: the prompt screen before any step, or a traceability check that
     * failed a step.
     */
    default void guardrailViolated(ReasonCode rule) {
    }

    /**
     * A guardrail stopped one step. {@code step} is the agent id, so the series stays bounded.
     */
    default void guardrailViolated(AgentId agent, String model, ReasonCode rule) {
    }

    /**
     * A readiness verdict asked questions and the run started waiting for their answers: one
     * clarification round. A pass that finds the run still waiting, with no new answer, is not one.
     */
    default void clarificationRound() {
    }

    /**
     * A pass screened the run's text. Text the screen's model judged in this process on an earlier
     * pass takes no time while it is among the 1,024 texts screened most recently.
     *
     * @param outcome {@link #ALLOWED}, or the code of the reason the screen refused a text for
     */
    default void screened(String outcome, Duration took) {
    }

    /**
     * A rule in {@code agent}'s pack asked a person, and a request opened.
     *
     * @param kind {@code review} or {@code failure}
     * @param rule the condition that fired: {@code always}, {@code output}, {@code failed} or
     *        {@code tries}
     */
    default void humanRequested(AgentId agent, String kind, String rule) {
    }

    /**
     * A person's decision on a request was recorded.
     *
     * @param outcome {@code approve}, {@code proceed}, {@code needs-info} or {@code reject}
     * @param waited from when the request opened to the decision
     */
    default void humanDecided(String kind, String outcome, Duration waited) {
    }

    /** An observer that hears nothing and runs the work as it is. */
    static RunObserver none() {
        return new RunObserver() {
        };
    }

    /** Every observer hears every event, and the first one's {@code observe} methods wrap the rest. */
    static RunObserver all(List<RunObserver> observers) {
        List<RunObserver> copy = List.copyOf(observers);
        return new RunObserver() {
            @Override
            public RunResult observeRun(WorkId work, Supplier<RunResult> pass) {
                Supplier<RunResult> wrapped = pass;
                for (RunObserver observer : copy.reversed()) {
                    Supplier<RunResult> inner = wrapped;
                    wrapped = () -> observer.observeRun(work, inner);
                }
                return wrapped.get();
            }

            @Override
            public <O> StepOutcome<O> observeStep(AgentId agent, Supplier<StepOutcome<O>> attempts) {
                Supplier<StepOutcome<O>> wrapped = attempts;
                for (RunObserver observer : copy.reversed()) {
                    Supplier<StepOutcome<O>> inner = wrapped;
                    wrapped = () -> observer.observeStep(agent, inner);
                }
                return wrapped.get();
            }

            @Override
            public void stepAttempted(AgentId agent, String outcome) {
                copy.forEach(observer -> observer.stepAttempted(agent, outcome));
            }

            @Override
            public void runStatusChanged(RunStatus status) {
                copy.forEach(observer -> observer.runStatusChanged(status));
            }

            @Override
            public void guardrailViolated(ReasonCode rule) {
                copy.forEach(observer -> observer.guardrailViolated(rule));
            }

            @Override
            public void guardrailViolated(AgentId agent, String model, ReasonCode rule) {
                copy.forEach(observer -> observer.guardrailViolated(agent, model, rule));
            }

            @Override
            public void clarificationRound() {
                copy.forEach(RunObserver::clarificationRound);
            }

            @Override
            public void screened(String outcome, Duration took) {
                copy.forEach(observer -> observer.screened(outcome, took));
            }

            @Override
            public void humanRequested(AgentId agent, String kind, String rule) {
                copy.forEach(observer -> observer.humanRequested(agent, kind, rule));
            }

            @Override
            public void humanDecided(String kind, String outcome, Duration waited) {
                copy.forEach(observer -> observer.humanDecided(kind, outcome, waited));
            }
        };
    }
}
