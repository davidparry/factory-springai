package com.davidparry.factory.domain.design;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.CheckId;
import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;

/**
 * Checks the design review. Its verdict is approved with no finding, or revise with at least one;
 * each finding says what it is about, a kind that fits that, the requirement it concerns, the problem
 * and the change, once. Against the board, each finding points at the design the run has now: a
 * component is an id on the newest component draft, a task an id on the newest task plan, and a
 * missing task the id of the component that cites its criterion. Its requirement is one that draft
 * cites, so the review cannot invent one. Whether the review is final is the factory's to say, so
 * whatever the agent put there is dropped. This checks what the review points at, not whether it is
 * right. A review that breaks a rule fails the attempt as {@code schema-invalid}.
 */
public final class DesignReviewGuard implements OutputGuard<DesignReview> {

    /** The id a pack's {@code required-checks} and a profile's rules name this guard by. */
    public static final CheckId CHECK = new CheckId("design-review-guard");

    private final MemoryCodec codec;

    public DesignReviewGuard(MemoryCodec codec) {
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    @Override
    public Set<CheckId> checks() {
        return Set.of(CHECK);
    }

    @Override
    public DesignReview verify(DesignReview output) {
        DesignReview checked = Objects.requireNonNull(output, "review").marked(false);
        if (!DesignReview.APPROVED.equals(checked.verdict()) && !DesignReview.REVISE.equals(checked.verdict())) {
            throw rejected("the verdict is approved or revise, not \"" + checked.verdict() + "\"");
        }
        if (checked.approved() != checked.findings().isEmpty()) {
            throw rejected(checked.approved() ? "an approved review has no findings; give revise with them, or approve"
                    + " with none" : "a review that asks for changes names at least one finding");
        }
        Set<String> given = new HashSet<>();
        for (DesignReview.Finding finding : checked.findings()) {
            if (!DesignReview.TARGETS.contains(finding.target())) {
                throw rejected("a finding is about one of " + String.join(", ", DesignReview.TARGETS) + ", not \""
                        + finding.target() + "\"");
            }
            List<String> kinds = DesignReview.COMPONENT.equals(finding.target()) ? DesignReview.COMPONENT_KINDS
                    : DesignReview.TASK_KINDS;
            if (!kinds.contains(finding.kind())) {
                throw rejected("a finding about a " + finding.target() + " is one of " + String.join(", ", kinds)
                        + ", not \"" + finding.kind() + "\"");
            }
            if (finding.ref().isEmpty() || finding.requirementId().isEmpty() || finding.problem().isEmpty()
                    || finding.change().isEmpty()) {
                throw rejected("the " + finding.kind() + " finding on \"" + finding.ref() + "\" needs what it points at,"
                        + " the requirement it concerns, the problem and the change");
            }
            if (!given.add(finding.target() + " " + finding.ref() + " " + finding.kind())) {
                throw rejected("the " + finding.kind() + " finding on " + finding.ref() + " is given twice");
            }
        }
        return checked;
    }

    @Override
    public DesignReview verify(DesignReview output, BoardView board) {
        DesignReview checked = verify(output);
        Objects.requireNonNull(board, "board");
        if (checked.findings().isEmpty()) {
            return checked;
        }
        ComponentDraft draft = DesignOutputs.newest(board, this.codec, AgentId.DESIGN_COMPONENTS, ComponentDraft.class);
        if (draft == null) {
            throw rejected("the component draft is missing");
        }
        TaskPlan plan = DesignOutputs.newest(board, this.codec, AgentId.DESIGN_TASK_PLAN, TaskPlan.class);
        Set<String> components = new TreeSet<>(draft.components().stream().map(ComponentDraft.Component::id).toList());
        Set<String> tasks = new TreeSet<>(plan == null ? List.of() : plan.tasks().stream().map(TaskPlan.Task::id).toList());
        Set<String> cited = new TreeSet<>(DesignOutputs.cited(draft));
        for (DesignReview.Finding finding : checked.findings()) {
            boolean onComponent = DesignReview.COMPONENT.equals(finding.target())
                    || DesignReview.MISSING_TASK.equals(finding.kind());
            Set<String> known = onComponent ? components : tasks;
            if (!known.contains(finding.ref())) {
                throw rejected("the " + finding.kind() + " finding points at \"" + finding.ref() + "\", which the "
                        + (onComponent ? "component draft" : "task plan") + " does not hold; "
                        + (DesignReview.MISSING_TASK.equals(finding.kind()) ? "a missing task points at the component"
                                + " that cites its criterion, " : "")
                        + "name one of " + (known.isEmpty() ? "none" : String.join(", ", known)));
            }
            if (!cited.contains(finding.requirementId())) {
                throw rejected("the finding on " + finding.ref() + " cites " + finding.requirementId()
                        + ", which no component cites; cite one of " + String.join(", ", cited));
            }
        }
        return checked;
    }

    private static StepFailureException rejected(String detail) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail));
    }
}
