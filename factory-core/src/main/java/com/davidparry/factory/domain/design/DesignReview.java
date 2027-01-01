package com.davidparry.factory.domain.design;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import com.davidparry.factory.domain.assurance.Assessed;
import com.davidparry.factory.domain.assurance.Assessment;

/**
 * Structured output of the {@code architecture.design-review} agent: whether the component draft and
 * the task plan carry the requirements into the product as it is laid out, and for a verdict of
 * {@code revise} the findings that say what is wrong and the change that fixes it. A component
 * finding sends the run back to the components, and the task plan after them; task findings alone
 * send it back to the task plan. The factory marks the review that still asks for changes on the
 * last round {@code final}, which a person decides instead, so {@code final} is optional in the
 * agent's schema, absent reads as not final, and whatever the agent put there is replaced.
 */
public record DesignReview(String verdict, List<Finding> findings,
        @JsonProperty(value = "final", required = false) Boolean last,
        @JsonProperty(required = false) @JsonInclude(JsonInclude.Include.NON_NULL) Assessment assessment)
        implements Assessed<DesignReview> {

    public DesignReview(String verdict, List<Finding> findings, Boolean last) {
        this(verdict, findings, last, null);
    }

    /** The design stands as it is. */
    public static final String APPROVED = "approved";

    /** The findings say what to change. */
    public static final String REVISE = "revise";

    /** A finding about a component of the draft. */
    public static final String COMPONENT = "component";

    /** A finding about a task of the plan. */
    public static final String TASK = "task";

    /** What a finding is about: a component or a task. */
    public static final List<String> TARGETS = List.of(COMPONENT, TASK);

    /**
     * What a component finding says: the component is not needed, one is missing, it holds more than
     * one responsibility, it duplicates what the product has, or its boundary is in the wrong place.
     */
    public static final List<String> COMPONENT_KINDS = List.of("extra-component", "missing-component",
            "mixed-responsibilities", "duplicates-existing", "wrong-boundary", "forbidden-dependency",
            "unhandled-state", "unhandled-failure", "unmet-security");

    /** A task finding whose criterion has no task, so it points at the component that cites the criterion. */
    public static final String MISSING_TASK = "missing-task";

    /**
     * What a task finding says: a criterion has no task, a task is not needed, a task is not tied to
     * the criterion it cites, or it is on the wrong component.
     */
    public static final List<String> TASK_KINDS = List.of(MISSING_TASK, "extra-task", "not-tied", "wrong-place");

    public DesignReview {
        verdict = verdict == null ? "" : verdict.strip();
        findings = findings == null ? List.of() : List.copyOf(findings);
        last = Boolean.TRUE.equals(last);
    }

    /** Whether the review lets the design stand. */
    public boolean approved() {
        return APPROVED.equals(this.verdict);
    }

    /** Whether a finding is about a component, so the components are drafted again before the task plan. */
    public boolean components() {
        return this.findings.stream().anyMatch(finding -> COMPONENT.equals(finding.target()));
    }

    /** The same verdict and findings, marked final, or not, by the factory. */
    public DesignReview marked(boolean closing) {
        return new DesignReview(this.verdict, this.findings, closing, this.assessment);
    }

    /**
     * An approval whose scores fall short is refused, since a review that asks for changes has to
     * point at what to change.
     */
    @Override
    public DesignReview heldTo(int threshold) {
        Assessment held = this.assessment.heldTo(threshold);
        held.requireConsistent(approved());
        return new DesignReview(this.verdict, this.findings, this.last, held);
    }

    /**
     * One thing to change. {@code ref} points at the design: a component as its id on the draft, a
     * task as its id on the plan, and a missing task as the id of the component that cites its
     * criterion. {@code requirementId} is the criterion the finding concerns, one the draft cites.
     */
    public record Finding(String target, String ref, String requirementId, String kind, String problem,
            String change) {

        public Finding {
            target = target == null ? "" : target.strip();
            ref = ref == null ? "" : ref.strip();
            requirementId = requirementId == null ? "" : requirementId.strip();
            kind = kind == null ? "" : kind.strip();
            problem = problem == null ? "" : problem.strip();
            change = change == null ? "" : change.strip();
        }

        /** The finding as the note the step that writes its target again is given. */
        public String note() {
            return this.kind + " in the " + this.target + " " + this.ref + " (" + this.requirementId + "): "
                    + this.problem + " Change: " + this.change;
        }
    }
}
