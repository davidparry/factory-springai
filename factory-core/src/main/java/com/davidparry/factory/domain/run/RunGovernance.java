package com.davidparry.factory.domain.run;

import java.util.Objects;

/**
 * Who is accountable for a run, and the {@link RiskTier} it was started at. Added to the run's
 * blackboard once, at its first start.
 *
 * @param owner the person accountable for the run, or blank when a start named none
 * @param tier the tier the start asked for
 */
public record RunGovernance(String owner, RiskTier tier) {

    public RunGovernance {
        owner = owner == null ? "" : owner.trim();
        Objects.requireNonNull(tier, "tier");
    }
}
