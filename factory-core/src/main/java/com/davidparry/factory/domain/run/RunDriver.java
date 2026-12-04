package com.davidparry.factory.domain.run;

/**
 * Drives one pass of a work's run and returns where it stopped. Calling it again resumes the run. A
 * run already in a final state is returned as it is, except a screen escalation whose texts are now
 * allowed. The factory's driver walks the pass on a Spring AI Agent graph.
 */
public interface RunDriver {

    RunResult run(RunRequest request);
}
