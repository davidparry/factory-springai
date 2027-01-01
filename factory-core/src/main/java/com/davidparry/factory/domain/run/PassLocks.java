package com.davidparry.factory.domain.run;

import java.util.Objects;
import java.util.function.Supplier;

import com.davidparry.factory.domain.memory.TextDigest;
import com.davidparry.factory.domain.memory.WorkId;

/**
 * One pass of a work's run at a time, across every instance that shares the board store: a pass that
 * starts while another pass of its work runs waits for that one to end, then runs on what the board
 * holds by then. Passes of different works do not wait for each other. Each work's renewable
 * lease is kept on a board of its own, {@code pass-lease-<sha256 of the work id>}. The work board
 * can also carry a fence that prevents a displaced graph pass from writing at a newer head.
 * Reentering the same work on the holding thread shares the outer owner's turn.
 */
public interface PassLocks {

    /** The prefix of every work's lease board, which no run's work may start with. */
    String PREFIX = "pass-lease-";

    /** Runs {@code pass} holding {@code work}'s turn, and gives the turn back when it returns or throws. */
    <T> T withLock(WorkId work, Supplier<T> pass);

    /** Locks that hold nothing, so every pass runs at once, for a caller that never overlaps itself. */
    static PassLocks none() {
        return new PassLocks() {
            @Override
            public <T> T withLock(WorkId work, Supplier<T> pass) {
                return pass.get();
            }
        };
    }

    /** The board that keeps {@code work}'s turn. */
    static WorkId board(WorkId work) {
        return new WorkId(PREFIX + TextDigest.sha256(Objects.requireNonNull(work, "work").value()));
    }

    /** Whether {@code work} is a work's lease board rather than a run's. */
    static boolean reserved(WorkId work) {
        return work.value().startsWith(PREFIX);
    }
}
