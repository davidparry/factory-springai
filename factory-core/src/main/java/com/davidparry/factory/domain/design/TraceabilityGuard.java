package com.davidparry.factory.domain.design;

import java.util.Objects;
import java.util.Set;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.CheckId;
import com.davidparry.factory.domain.agent.OutputGuard;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;

/**
 * Checks the traceability agent's report against the board: it must cover every requirement id on
 * the newest component draft and name no id that draft lacks, and every task in the newest task
 * plan must cite an id on the draft. Any mismatch, or a board without a draft, fails the attempt as
 * a semantic {@code traceability} failure.
 */
public final class TraceabilityGuard implements OutputGuard<TraceabilityReport> {

    /** The id a pack's {@code required-checks} and a profile's rules name this guard by. */
    public static final CheckId CHECK = new CheckId("traceability-guard");

    private final MemoryCodec codec;

    public TraceabilityGuard(MemoryCodec codec) {
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    @Override
    public Set<CheckId> checks() {
        return Set.of(CHECK);
    }

    /** Always fails: the report can only be checked against the board. */
    @Override
    public TraceabilityReport verify(TraceabilityReport output) {
        throw new StepFailureException(
                new StepFailure.Semantic(ReasonCode.TRACEABILITY, "traceability needs the board"));
    }

    /** Checks the report against the newest successful draft and task plan on {@code board}. */
    @Override
    public TraceabilityReport verify(TraceabilityReport output, BoardView board) {
        Objects.requireNonNull(output, "report");
        Objects.requireNonNull(board, "board");
        ComponentDraft draft = DesignOutputs.newest(board, this.codec, AgentId.DESIGN_COMPONENTS,
                ComponentDraft.class);
        if (draft == null) {
            throw rejected("the component draft is missing");
        }
        Set<String> onDraft = DesignOutputs.cited(draft);
        for (String id : onDraft) {
            if (!output.coveredRequirementIds().contains(id)) {
                throw rejected(id + " is absent from the report");
            }
        }
        for (String id : output.coveredRequirementIds()) {
            if (!onDraft.contains(id)) {
                throw rejected(id + " is absent from the draft");
            }
        }
        TaskPlan plan = DesignOutputs.newest(board, this.codec, AgentId.DESIGN_TASK_PLAN, TaskPlan.class);
        if (plan != null) {
            for (TaskPlan.Task task : plan.tasks()) {
                if (!onDraft.contains(task.requirementId())) {
                    throw rejected(task.requirementId() + " is absent from the draft");
                }
            }
        }
        return output;
    }

    private static StepFailureException rejected(String detail) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.TRACEABILITY, detail));
    }
}
