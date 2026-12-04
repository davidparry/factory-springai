package com.davidparry.factory.domain.run;

/**
 * Drives one pass of a work's run and returns where it stopped. Calling it again resumes the run. A
 * run already in a final state is returned as it is, except a screen escalation whose texts are now
 * allowed. {@code factory.runs.engine} picks the driver: {@link RunCoordinator}, or the graph engine
 * built on Spring AI Agent.
 */
public interface RunDriver {

    RunResult run(RunRequest request);
}
