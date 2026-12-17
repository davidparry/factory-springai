package com.davidparry.factory.domain.readiness;

import java.util.Objects;
import java.util.Set;

import com.davidparry.factory.domain.agent.CheckId;
import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;

/**
 * Checks the architecture survey's brief. The survey agent is only called with a non-empty index
 * of the checkout, so its brief needs a narrative; an empty one would leave every later step
 * without the picture it was asked for. A blank narrative fails the attempt as
 * {@code schema-invalid}, and the retry is told why.
 */
public final class ArchitectureBriefGuard implements OutputGuard<ArchitectureBrief> {

    /** The id a pack's {@code required-checks} and a profile's rules name this guard by. */
    public static final CheckId CHECK = new CheckId("architecture-brief-guard");

    @Override
    public Set<CheckId> checks() {
        return Set.of(CHECK);
    }

    @Override
    public ArchitectureBrief verify(ArchitectureBrief output) {
        Objects.requireNonNull(output, "brief");
        if (output.empty()) {
            throw new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID,
                    "the survey read an index of the checkout and wrote no narrative"));
        }
        return output;
    }
}
