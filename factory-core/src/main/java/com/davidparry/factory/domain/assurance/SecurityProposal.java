package com.davidparry.factory.domain.assurance;

/**
 * A fix the security review proposes for one finding.
 *
 * @param finding the finding this proposal answers
 * @param severity a {@link Severity} code
 * @param fix how later steps remove the finding
 * @param requirement the constraint later steps must meet
 */
public record SecurityProposal(String finding, String severity, String fix, String requirement) {

    public SecurityProposal {
        finding = Texts.of(finding);
        severity = Severity.of(severity).code();
        fix = Texts.of(fix);
        requirement = Texts.of(requirement);
    }

    /** Whether this proposal answers a critical finding. */
    public boolean critical() {
        return Severity.of(this.severity) == Severity.CRITICAL;
    }
}
