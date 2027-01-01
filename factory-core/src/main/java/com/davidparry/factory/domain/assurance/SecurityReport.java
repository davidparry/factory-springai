package com.davidparry.factory.domain.assurance;

import java.util.List;

/** What a checkpoint records: the review and the rating code computed from it. */
public record SecurityReport(String checkpoint, SecurityRating rating, SecurityReview review) {

    public static final String BASELINE = "baseline";
    public static final String ALTERNATIVES = "alternatives";
    public static final String DESIGN = "design";
    public static final String CODE = "code";
    public static final String ACCEPTANCE = "acceptance";
    public static final String IMPROVEMENT = "improvement";
    public static final String STANDALONE = "standalone";

    public static SecurityReport of(String checkpoint, SecurityReview review) {
        return new SecurityReport(checkpoint, review.rating(), review);
    }

    /** Whether a critical finding holds the run here. */
    public boolean blocked() {
        return this.rating.blocked();
    }

    /** The critical findings, one per line. */
    public List<String> blockers() {
        return this.review.about("").stream().filter(SecurityFinding::critical).map(SecurityFinding::line).toList();
    }
}
