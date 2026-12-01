package com.davidparry.factory.domain.agent;

import java.util.Objects;

/**
 * One attempt at a step, as the agent sees it: its number, why the previous attempt failed, the
 * memory selection it may reuse, and the report it fills in.
 *
 * @param number the attempt's number for this step, counting attempts made before a restart
 * @param retryNote one line on why the previous attempt failed, or {@code null}
 * @param priorSelection the memory selection the previous attempt used, reused while the
 *        candidates are unchanged; {@code null} when there was none
 * @param priorFingerprint the fingerprint {@code priorSelection} was made for
 * @param report where the agent records what this attempt cost and chose
 */
public record AttemptContext(StepKey step, int number, String retryNote, ContextSelection priorSelection,
        String priorFingerprint, AttemptReport report) {

    public AttemptContext {
        Objects.requireNonNull(step, "step");
        if (number < 1) {
            throw new IllegalArgumentException("Attempts are numbered from 1, not " + number);
        }
        Objects.requireNonNull(report, "report");
    }

    /** The first attempt at {@code step}: no retry note, no prior selection, a fresh report. */
    public static AttemptContext first(StepKey step) {
        return new AttemptContext(step, 1, null, null, null, new AttemptReport());
    }
}
