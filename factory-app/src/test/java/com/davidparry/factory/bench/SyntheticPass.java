package com.davidparry.factory.bench;

import java.util.List;

import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.run.RunStatus;

/**
 * An improvement agent's input: a finished pass as the improvement workflow leases it, with the
 * replay rows it reads.
 *
 * @param metrics the pass's metric snapshot, or {@code null}
 */
public record SyntheticPass(RunStatus status, String metrics, List<Turn> turns) {

    public SyntheticPass {
        turns = turns == null ? List.of() : List.copyOf(turns);
    }

    /** One replay row: who wrote it, on which attempt and model, and what it holds. */
    public record Turn(String agent, Integer attempt, String parentAgent, String model, TurnKind kind, String payload) {
    }
}
