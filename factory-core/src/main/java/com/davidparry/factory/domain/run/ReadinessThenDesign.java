package com.davidparry.factory.domain.run;

import java.util.Objects;
import java.util.Optional;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.RequirementsAndDraft;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;

/**
 * The factory's {@link RunPolicy}: has the readiness agent judge the requirements, waits for
 * answers while they need clarification, then runs the design steps and traceability. Every step
 * works from the requirements on the board, and the task plan and traceability also from the
 * component draft their answers are checked against. A clarification round is a wait for a
 * prior-qa entry newer than the verdict, not an agent step.
 *
 * <ul>
 * <li>No requirements: escalate.</li>
 * <li>No readiness verdict yet: run {@code readiness#1}.</li>
 * <li>READY: {@code design.components}, {@code design.risks}, {@code design.task-plan}, then
 * {@code traceability}, then complete.</li>
 * <li>NEEDS_CLARIFICATION: wait for answers; answers newer than the verdict start the next round;
 * a verdict on the last allowed round escalates.</li>
 * <li>A verdict without a status: escalate.</li>
 * </ul>
 */
public final class ReadinessThenDesign implements RunPolicy {

    @Override
    public NextStep next(RunBoard board, RunLimits limits) {
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(limits, "limits");
        Optional<String> requirements = board.requirements();
        if (requirements.isEmpty()) {
            return new NextStep.Escalate("no-requirements");
        }
        int round = 0;
        RecordedAttempt verdictAttempt = null;
        for (int next = 1;; next++) {
            Optional<RecordedAttempt> done = board.succeeded(StepKey.of(AgentId.READINESS, next));
            if (done.isEmpty()) {
                break;
            }
            round = next;
            verdictAttempt = done.get();
        }
        if (verdictAttempt == null) {
            return readiness(1, requirements.get());
        }
        ReadinessVerdict verdict = board.output(verdictAttempt, ReadinessVerdict.class);
        return switch (verdict.status()) {
            case READY -> designChain(board, requirements.get());
            case NEEDS_CLARIFICATION -> {
                if (round >= limits.maxClarificationRounds()) {
                    yield new NextStep.Escalate("clarification-rounds");
                }
                boolean answered = board.newestSequence(MemoryId.PRIOR_QA) > verdictAttempt.entry().sequence();
                yield answered ? readiness(round + 1, requirements.get()) : new NextStep.Wait("awaiting-answers");
            }
            case null -> new NextStep.Escalate("unknown-verdict");
        };
    }

    private static NextStep readiness(int round, String requirements) {
        return new NextStep.Run<>(StepKey.of(AgentId.READINESS, round), AgentId.READINESS,
                new RequirementsDocument(requirements), RequirementsDocument.class, ReadinessVerdict.class);
    }

    private static NextStep designChain(RunBoard board, String requirements) {
        RequirementsDocument document = new RequirementsDocument(requirements);
        Optional<RecordedAttempt> components = board.succeeded(StepKey.of(AgentId.DESIGN_COMPONENTS, 1));
        if (components.isEmpty()) {
            return step(AgentId.DESIGN_COMPONENTS, document, ComponentDraft.class);
        }
        if (board.succeeded(StepKey.of(AgentId.DESIGN_RISKS, 1)).isEmpty()) {
            return step(AgentId.DESIGN_RISKS, document, RiskList.class);
        }
        RequirementsAndDraft drafted = new RequirementsAndDraft(requirements,
                board.output(components.get(), ComponentDraft.class));
        if (board.succeeded(StepKey.of(AgentId.DESIGN_TASK_PLAN, 1)).isEmpty()) {
            return step(AgentId.DESIGN_TASK_PLAN, drafted, TaskPlan.class);
        }
        if (board.succeeded(StepKey.of(AgentId.TRACEABILITY, 1)).isEmpty()) {
            return step(AgentId.TRACEABILITY, drafted, TraceabilityReport.class);
        }
        return new NextStep.Complete();
    }

    private static <O> NextStep step(AgentId agent, RequirementsDocument document, Class<O> output) {
        return new NextStep.Run<>(StepKey.of(agent, 1), agent, document, RequirementsDocument.class, output);
    }

    private static <O> NextStep step(AgentId agent, RequirementsAndDraft drafted, Class<O> output) {
        return new NextStep.Run<>(StepKey.of(agent, 1), agent, drafted, RequirementsAndDraft.class, output);
    }
}
