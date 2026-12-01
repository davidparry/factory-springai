package com.davidparry.factory.domain.improvement;

import java.util.List;
import java.util.Objects;

/**
 * The improvement workflow for one stopped pass: triage, draft, and review. It runs off the
 * factory's thread. Its own model calls are not factory runs and are not recorded.
 */
public interface ImprovementWorkflow {

    /**
     * Names the agent that failed, drafts one allowlisted fix, and reviews it with one redraft.
     * {@link Decision#accepted()} is false when review still rejects the draft after that redraft.
     */
    Decision decide(LeasedPass pass, List<ReplayTurn> turns);

    /** The judgment to store, and whether review accepted a publishable draft. */
    record Decision(Judgment judgment, boolean accepted) {

        public Decision {
            Objects.requireNonNull(judgment, "judgment");
        }
    }
}
