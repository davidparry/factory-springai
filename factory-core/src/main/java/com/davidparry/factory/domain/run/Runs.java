package com.davidparry.factory.domain.run;

import java.util.List;
import java.util.Optional;

import com.davidparry.factory.domain.memory.WorkId;

/**
 * Starts, answers and reads the run of each work. A run is one agent process whose id is its work,
 * so a second start of a work that has a run reads that run instead of starting another.
 */
public interface Runs {

    /**
     * Starts the run for {@code request.work()} from {@code requirements} and drives it until it
     * waits or ends. A work that has a run already is driven again from where it stopped.
     */
    RunResult start(RunRequest request, String requirements);

    /**
     * Records {@code text} as the answer to the questions the run waits on, and drives it again. An
     * answer to a run that is not waiting for answers is kept for the screen and changes nothing else.
     *
     * @throws IllegalArgumentException when {@code work} has no run
     */
    RunResult answer(WorkId work, String text);

    /** Drives a waiting run again after a person decided, from where it waits. */
    RunResult resume(WorkId work);

    /** Where the run on {@code work} stands now, or empty when the work has none. */
    Optional<RunState> state(WorkId work);

    /** Who answers for the run on {@code work} and its risk tier, or empty when it has no run or recorded neither. */
    Optional<RunGovernance> governance(WorkId work);

    /**
     * Every object the run on {@code work} can see on its blackboard, oldest first, or empty when the
     * work has no run.
     */
    Optional<List<Object>> board(WorkId work);
}
