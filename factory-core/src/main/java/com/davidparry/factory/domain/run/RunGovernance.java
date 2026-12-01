package com.davidparry.factory.domain.run;

import java.util.Objects;

/**
 * Who is accountable for a run, and the {@link RiskTier} it was started at. Written once, on the
 * {@code governance} slice, at the run's first start. A board from before this record existed has
 * no slice.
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
