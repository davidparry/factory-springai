package com.davidparry.factory.domain.assurance;

/**
 * One security weakness.
 *
 * @param area the part of the system it concerns, such as {@code auth}, {@code secrets} or {@code dependencies}
 * @param severity a {@link Severity} code
 * @param subject the alternative it concerns, when alternatives are compared; empty otherwise
 */
public record SecurityFinding(String area, String severity, String title, String evidence, String remediation,
        String subject) {

    public SecurityFinding {
        area = Texts.of(area);
        severity = Severity.of(severity).code();
        title = Texts.of(title);
        evidence = Texts.of(evidence);
        remediation = Texts.of(remediation);
        subject = Texts.of(subject);
    }

    public Severity level() {
        return Severity.of(this.severity);
    }

    public boolean critical() {
        return level() == Severity.CRITICAL;
    }

    public String line() {
        return "[" + this.severity + "] " + this.area + ": " + this.title + " (" + this.evidence + ") Fix: "
                + this.remediation;
    }
}
