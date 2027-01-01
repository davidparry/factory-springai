package com.davidparry.factory.domain.assurance;

import java.util.List;

/**
 * What the Security Agent reads at one checkpoint.
 *
 * @param evidence what code found in the repository and in the factory's own permissions
 * @param known the findings code already made
 * @param required the security requirements earlier checkpoints set
 * @param subject the work under review
 * @param autoApprove whether a critical proposal is accepted without a person; true when omitted
 */
public record SecurityBrief(String checkpoint, String evidence, List<SecurityFinding> known, List<String> required,
        String subject, Boolean autoApprove) {

    /** A brief whose run auto-approves a critical proposal. */
    public SecurityBrief(String checkpoint, String evidence, List<SecurityFinding> known, List<String> required,
            String subject) {
        this(checkpoint, evidence, known, required, subject, true);
    }

    public SecurityBrief {
        evidence = JudgeBrief.cap(evidence);
        known = List.copyOf(known);
        required = List.copyOf(required);
        subject = JudgeBrief.cap(subject);
        autoApprove = autoApprove == null || autoApprove;
    }

    public String render() {
        return "Checkpoint: " + this.checkpoint
                + "\n\n## Auto-approve\n" + (this.autoApprove ? "on" : "off")
                + "\n\n## Evidence\n" + this.evidence
                + "\n\n## Findings code already made\n"
                + String.join("\n", this.known.stream().map(SecurityFinding::line).toList())
                + "\n\n## Security requirements already set\n" + String.join("\n", this.required)
                + "\n\n## Work under review\n" + this.subject;
    }
}
