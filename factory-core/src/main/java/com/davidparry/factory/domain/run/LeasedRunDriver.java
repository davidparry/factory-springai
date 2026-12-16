package com.davidparry.factory.domain.run;

import java.util.Objects;

/**
 * A {@link RunDriver} whose passes of one work take turns in {@link PassLocks}: a pass that starts
 * while another pass of its work runs waits for that one to end, then resumes the run from what the
 * board holds by then, so no step of the run starts twice at once.
 */
public final class LeasedRunDriver implements RunDriver {

    private final RunDriver runs;

    private final PassLocks locks;

    public LeasedRunDriver(RunDriver runs, PassLocks locks) {
        this.runs = Objects.requireNonNull(runs, "runs");
        this.locks = Objects.requireNonNull(locks, "locks");
    }

    @Override
    public RunResult run(RunRequest request) {
        return this.locks.withLock(request.work(), () -> this.runs.run(request));
    }
}
