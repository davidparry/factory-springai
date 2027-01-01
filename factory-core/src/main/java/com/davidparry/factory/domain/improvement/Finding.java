package com.davidparry.factory.domain.improvement;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

import com.davidparry.factory.domain.assurance.Severity;

/**
 * One thing with room for improvement, in the factory itself or in an application it works on.
 *
 * @param id the fingerprint of its category, scope, area and title, so the same finding is kept once
 * @param scope the application it concerns; {@link #FACTORY} for the framework
 * @param area the agent or part of the system it concerns
 * @param source who found it
 * @param work the work it was last seen in
 * @param priority 1 is the most urgent
 * @param acceptance what must hold for it to count as fixed
 * @param seen how many times it was reported
 */
public record Finding(String id, Category category, String scope, String area, String title, String source,
        String work, String evidence, Severity severity, String impact, String action, int priority,
        String acceptance, Status status, int seen) {

    public static final String FACTORY = "factory";

    public enum Category {
        FRAMEWORK, APPLICATION
    }

    public enum Status {
        OPEN, IN_PROGRESS, FIXED, VERIFIED, REOPENED;

        /** Whether the finding still asks for work. */
        public boolean active() {
            return this != FIXED && this != VERIFIED;
        }
    }

    /** A new open finding, whose priority follows its severity. */
    public static Finding open(Category category, String scope, String area, String title, String source,
            String work, String evidence, Severity severity, String impact, String action, String acceptance) {
        String key = (category + "|" + scope + "|" + area + "|" + title).toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
        String id = UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString();
        return new Finding(id, category, scope, area, title, source, work, evidence, severity, impact, action,
                severity.ordinal() + 1, acceptance, Status.OPEN, 1);
    }

    public Finding moved(Status next) {
        return new Finding(this.id, this.category, this.scope, this.area, this.title, this.source, this.work,
                this.evidence, this.severity, this.impact, this.action, this.priority, this.acceptance, next,
                this.seen);
    }

    /** This finding seen again as {@code again}: a fixed or verified one reopens. */
    Finding again(Finding again) {
        Status next = this.status.active() ? this.status : Status.REOPENED;
        return new Finding(this.id, this.category, this.scope, this.area, this.title, again.source, again.work,
                again.evidence, again.severity, again.impact, again.action, again.priority, again.acceptance, next,
                this.seen + 1);
    }

    public String line() {
        return "[" + this.severity.code() + "] " + this.area + ": " + this.title + ". " + this.action;
    }
}
