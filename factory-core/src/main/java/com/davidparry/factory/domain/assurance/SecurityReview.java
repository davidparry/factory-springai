package com.davidparry.factory.domain.assurance;

import java.util.ArrayList;
import java.util.List;

/**
 * The Security Agent's reply at one checkpoint.
 *
 * @param summary what was assessed and the main risks
 * @param requirements the security requirements later steps must meet
 * @param options a score per alternative, when alternatives are compared
 * @param proposals the fixes a rejection proposes; empty when the review found nothing
 */
public record SecurityReview(String summary, double confidence, List<SecurityFinding> findings,
        List<String> requirements, List<OptionScore> options, List<SecurityProposal> proposals) {

    /** A reply with no proposals, for a review that found nothing or a test that records one. */
    public SecurityReview(String summary, double confidence, List<SecurityFinding> findings, List<String> requirements,
            List<OptionScore> options) {
        this(summary, confidence, findings, requirements, options, List.of());
    }

    public SecurityReview {
        summary = Texts.of(summary);
        confidence = Math.clamp(confidence, 0.0, 1.0);
        findings = Texts.of(findings);
        requirements = Texts.of(requirements);
        options = Texts.of(options);
        proposals = Texts.of(proposals);
    }

    /** This review with the findings code made ahead of the model's. */
    public SecurityReview with(List<SecurityFinding> found) {
        List<SecurityFinding> all = new ArrayList<>(found);
        all.addAll(this.findings);
        return new SecurityReview(this.summary, this.confidence, all, this.requirements, this.options, this.proposals);
    }

    /** The findings that concern the whole change, or {@code subject} alone. */
    public List<SecurityFinding> about(String subject) {
        return this.findings.stream().filter(finding -> finding.subject().equals(subject)).toList();
    }

    public SecurityRating rating() {
        return SecurityRating.of(about(""), this.confidence);
    }

    /** Whether the review found a weakness. */
    public boolean rejected() {
        return !this.findings.isEmpty();
    }

    /** The proposals that answer a critical finding, in the order they were written. */
    public List<SecurityProposal> criticalProposals() {
        return this.proposals.stream().filter(SecurityProposal::critical).toList();
    }
}
