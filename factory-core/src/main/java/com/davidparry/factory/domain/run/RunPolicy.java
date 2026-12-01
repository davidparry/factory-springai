package com.davidparry.factory.domain.run;

/**
 * Decides a run's next step from what its board holds and the run's limits, and nothing else, so
 * it can be asked again after every step and after a restart and give the same answer.
 */
@FunctionalInterface
public interface RunPolicy {

    /** What the run on {@code board} should do next, within {@code limits}. */
    NextStep next(RunBoard board, RunLimits limits);
}
