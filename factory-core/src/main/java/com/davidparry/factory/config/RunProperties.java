package com.davidparry.factory.config;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.davidparry.factory.domain.agent.RetryPolicy;
import com.davidparry.factory.domain.run.RunLimits;

/**
 * {@code factory.runs}: how a run retries its steps, when it stops, which board slices it promotes
 * to its memory contexts when it completes, and which engine drives it. Anything left out keeps the
 * default of {@link RetryPolicy#defaults()} or {@link RunLimits#defaults()}, and the coordinator.
 */
@ConfigurationProperties("factory.runs")
public record RunProperties(Integer maxSteps, Long maxTokens, Duration maxDuration, Integer maxClarificationRounds,
        Duration stepDeadline, Integer transientRetries, Integer conflictRetries, Integer semanticRetries,
        Integer maxConsecutiveFailures, Duration initialBackoff, Double backoffMultiplier, Duration maxBackoff,
        List<String> promoteSlices, Engine engine) {

    /** What drives a run's passes. */
    public enum Engine {

        /** {@code RunCoordinator}'s loop. */
        COORDINATOR,

        /** The same pass on a Spring AI Agent graph, which keeps its checkpoints on the run's board. */
        GRAPH
    }

    RetryPolicy toRetryPolicy() {
        RetryPolicy defaults = RetryPolicy.defaults();
        return new RetryPolicy(or(this.transientRetries, defaults.transientRetries()),
                or(this.conflictRetries, defaults.conflictRetries()),
                or(this.semanticRetries, defaults.semanticRetries()),
                or(this.maxConsecutiveFailures, defaults.maxConsecutiveFailures()),
                or(this.initialBackoff, defaults.initialBackoff()), or(this.backoffMultiplier, defaults.multiplier()),
                or(this.maxBackoff, defaults.maxBackoff()), or(this.stepDeadline, defaults.stepDeadline()));
    }

    RunLimits toLimits() {
        RunLimits defaults = RunLimits.defaults();
        return new RunLimits(or(this.maxSteps, defaults.maxSteps()), or(this.maxTokens, defaults.maxTokens()),
                or(this.maxDuration, defaults.maxDuration()),
                or(this.maxClarificationRounds, defaults.maxClarificationRounds()),
                this.promoteSlices == null ? defaults.promoteSlices() : this.promoteSlices);
    }

    Engine toEngine() {
        return or(this.engine, Engine.COORDINATOR);
    }

    private static <T> T or(T value, T fallback) {
        return value == null ? fallback : value;
    }
}
