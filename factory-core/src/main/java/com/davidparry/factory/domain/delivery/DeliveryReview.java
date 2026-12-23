package com.davidparry.factory.domain.delivery;

import java.util.List;

/** An independent judgment of the delivered change. No field in this reply can attest to a build. */
public record DeliveryReview(boolean approved, List<Finding> findings) {

    public DeliveryReview {
        findings = findings == null ? List.of() : List.copyOf(findings);
    }

    /** A requirement, actual changed file, specific test, and how the implementation meets or misses the requirement. */
    public record Finding(String repository, String requirementId, String path, String test, String explanation) {
    }
}
