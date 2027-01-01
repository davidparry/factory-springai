package com.davidparry.factory.domain.testing;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import com.davidparry.factory.domain.assurance.Assessed;
import com.davidparry.factory.domain.assurance.Assessment;

/**
 * Structured output of the {@code architecture.review} agent: whether the scenarios, the unit tests,
 * the stubs and the methods the testing steps wrote carry the requirements and the design into the
 * code as it is laid out, and for a verdict of {@code revise} the findings that say what is wrong and
 * the change that fixes it. A scenario finding sends the run back to the scenarios, and the unit tests
 * after them; findings about the code alone send it back to the unit tests. The factory marks the
 * review that still asks for changes on the last round {@code final}, which a person decides instead,
 * so {@code final} is optional in the agent's schema, absent reads as not final, and whatever the
 * agent put there is replaced.
 */
public record ArchitectureReview(String verdict, List<Finding> findings,
        @JsonProperty(value = "final", required = false) Boolean last,
        @JsonProperty(required = false) String redFingerprint,
        @JsonProperty(required = false) @JsonInclude(JsonInclude.Include.NON_NULL) Assessment assessment)
        implements Assessed<ArchitectureReview> {

    public ArchitectureReview(String verdict, List<Finding> findings, Boolean last, String redFingerprint) {
        this(verdict, findings, last, redFingerprint, null);
    }

    public ArchitectureReview(String verdict, List<Finding> findings, Boolean last) {
        this(verdict, findings, last, "");
    }

    /** The tests stand as they are. */
    public static final String APPROVED = "approved";

    /** The findings say what to change. */
    public static final String REVISE = "revise";

    /** A finding about a scenario of the draft. */
    public static final String SCENARIO = "scenario";

    /** What a finding is about: a scenario, a stub, a method added to a type that exists, or a test file. */
    public static final List<String> TARGETS = List.of(SCENARIO, "stub", "member", "test");

    /** What a scenario finding says: it states a rule otherwise, leaves one out, or adds behavior none asked for. */
    public static final List<String> SCENARIO_KINDS = List.of("misstated-rule", "missing-rule", "extra-behavior");

    /** What a finding about a stub, a method or a test says. */
    public static final List<String> CODE_KINDS = List.of("belongs-on-existing-type", "duplicates-existing",
            "wrong-place", "breaks-layering", "design-mismatch", "test-not-tied",
            "forbidden-dependency", "unhandled-state", "unhandled-failure");

    /** The kinds whose finding names, as its home, the existing type the code belongs on. */
    public static final List<String> HOMED = List.of("belongs-on-existing-type", "duplicates-existing");

    public ArchitectureReview {
        verdict = verdict == null ? "" : verdict.strip();
        findings = findings == null ? List.of() : List.copyOf(findings);
        last = Boolean.TRUE.equals(last);
        redFingerprint = redFingerprint == null ? "" : redFingerprint;
    }

    /** Whether the review lets the tests stand. */
    public boolean approved() {
        return APPROVED.equals(this.verdict);
    }

    /** Whether a finding is about a scenario, so the scenarios are written again before the unit tests. */
    public boolean scenarios() {
        return this.findings.stream().anyMatch(finding -> SCENARIO.equals(finding.target()));
    }

    /** The same verdict and findings, marked final, or not, by the factory. */
    public ArchitectureReview marked(boolean closing) {
        return reviewed(closing, this.redFingerprint);
    }

    /** Pins the accepted RED checkout, independently of any fingerprint in the model's output. */
    public ArchitectureReview reviewed(boolean closing, String fingerprint) {
        return new ArchitectureReview(this.verdict, this.findings, closing, fingerprint, this.assessment);
    }

    @Override
    public ArchitectureReview heldTo(int threshold) {
        Assessment held = this.assessment.heldTo(threshold);
        held.requireConsistent(approved());
        return new ArchitectureReview(this.verdict, this.findings, this.last, this.redFingerprint, held);
    }

    /**
     * One thing to change. {@code ref} points at what this run wrote: a scenario as its feature file's
     * path, {@code #} and its name; a stub as its type; a method added to a type that exists as the
     * type, {@code #} and the method's name; a test as its file's path. {@code home} is the existing
     * production type the code belongs on, required for the kinds in {@link #HOMED}.
     */
    public record Finding(String target, String ref, String requirementId, String kind, String problem,
            String change, @JsonProperty(required = false) String home) {

        public Finding {
            target = target == null ? "" : target.strip();
            ref = ref == null ? "" : ref.strip();
            requirementId = requirementId == null ? "" : requirementId.strip();
            kind = kind == null ? "" : kind.strip();
            problem = problem == null ? "" : problem.strip();
            change = change == null ? "" : change.strip();
            home = home == null ? "" : home.strip();
        }

        /** The finding as the note the step that writes its target again is given. */
        public String note() {
            return this.kind + " in the " + this.target + " " + this.ref + " (" + this.requirementId + "): "
                    + this.problem + " Change: " + this.change + (this.home.isEmpty() ? "" : " Its home: " + this.home + ".");
        }
    }
}
