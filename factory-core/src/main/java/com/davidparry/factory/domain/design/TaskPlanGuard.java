package com.davidparry.factory.domain.design;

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
 * Checks the design-task-plan agent's tasks against the board: every task must cite a requirement
 * id a component on the newest draft cites. A task that cites any other id, or a board without a
 * draft, fails the attempt as a semantic {@code traceability} failure, so the step's own retry can
 * mend the plan before traceability checks it again.
 */
public final class TaskPlanGuard implements OutputGuard<TaskPlan> {

    /** The id a pack's {@code required-checks} and a profile's rules name this guard by. */
    public static final CheckId CHECK = new CheckId("task-plan-guard");

    private final MemoryCodec codec;

    public TaskPlanGuard(MemoryCodec codec) {
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    @Override
    public Set<CheckId> checks() {
        return Set.of(CHECK);
    }

    /** Always fails: the tasks can only be checked against the draft on the board. */
    @Override
    public TaskPlan verify(TaskPlan output) {
        throw new StepFailureException(
                new StepFailure.Semantic(ReasonCode.TRACEABILITY, "the task plan needs the board"));
    }

    /** Checks every task against the ids the newest successful draft on {@code board} cites. */
    @Override
    public TaskPlan verify(TaskPlan output, BoardView board) {
        Objects.requireNonNull(output, "plan");
        Objects.requireNonNull(board, "board");
        ComponentDraft draft = DesignOutputs.newest(board, this.codec, AgentId.DESIGN_COMPONENTS,
                ComponentDraft.class);
        if (draft == null) {
            throw rejected("the component draft is missing");
        }
        Set<String> cited = DesignOutputs.cited(draft);
        for (TaskPlan.Task task : output.tasks()) {
            if (!cited.contains(task.requirementId())) {
                throw rejected(task.id() + " cites " + task.requirementId()
                        + ", which no component cites; cite one of " + String.join(", ", new TreeSet<>(cited)));
            }
        }
        return output;
    }

    private static StepFailureException rejected(String detail) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.TRACEABILITY, detail));
    }
}
