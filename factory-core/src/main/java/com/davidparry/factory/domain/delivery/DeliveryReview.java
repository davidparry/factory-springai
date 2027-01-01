package com.davidparry.factory.domain.delivery;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import com.davidparry.factory.domain.assurance.Assessed;
import com.davidparry.factory.domain.assurance.Assessment;

/** An independent judgment of the delivered change. No field in this reply can attest to a build. */
public record DeliveryReview(boolean approved, List<Finding> findings,
        @JsonProperty(required = false) @JsonInclude(JsonInclude.Include.NON_NULL) Assessment assessment)
        implements Assessed<DeliveryReview> {

    public DeliveryReview {
        findings = findings == null ? List.of() : List.copyOf(findings);
    }

    public DeliveryReview(boolean approved, List<Finding> findings) {
        this(approved, findings, null);
    }

    /** Code decides: an approval whose scores fall short is a rejection. */
    @Override
    public DeliveryReview heldTo(int threshold) {
        Assessment held = this.assessment.heldTo(threshold);
        return new DeliveryReview(this.approved && held.accepted(), this.findings, held);
    }

    /** A requirement, actual changed file, specific test, and how the implementation meets or misses the requirement. */
    public record Finding(String repository, String requirementId, String path, String test, String explanation) {
    }
}
