package com.davidparry.factory.adapter.graph;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.RequirementsAndDraft;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.ProjectCatalog;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RepositoryUrls.Found;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.domain.run.RecordedAttempt;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.domain.run.RunState;

/**
 * Where a run on the graph goes next, read from its board alone, so a pass resumed from any
 * checkpoint, or from none, goes where the board says. The readiness agent judges the requirements,
 * under the work's client id and the repositories mapped to it, the run waits for answers while they
 * need clarification, the catalog agent writes their acceptance criteria, then the design steps and
 * traceability run, and the run completes. Every step works from the requirements on the board, and
 * the task plan and traceability also from the component draft their answers are checked against. A
 * clarification round is a wait for a prior-qa entry newer than the verdict, not a step.
 *
 * <ul>
 * <li>No requirements: escalate with {@code no-requirements}.</li>
 * <li>No readiness verdict yet: {@code readiness#1}.</li>
 * <li>READY: {@code requirements.catalog}, then {@code design.components}, {@code design.risks},
 * {@code design.task-plan}, then {@code traceability}, then complete. Design runs only after the
 * catalog step has succeeded.</li>
 * <li>NEEDS_CLARIFICATION: wait for answers; answers newer than the verdict start the next round; a
 * verdict on the last allowed round has run out of rounds.</li>
 * <li>A verdict without a status: escalate with {@code unknown-verdict}.</li>
 * </ul>
 */
final class FactoryRoute {

    static final String AWAIT_ANSWERS = "await-answers";

    static final String ROUNDS_EXHAUSTED = "rounds-exhausted";

    static final String ESCALATE = "escalate";

    static final String COMPLETE = "complete";

    /** The step nodes, one per agent, in the order a run reaches them. */
    static final List<String> STEPS = List.of(AgentId.READINESS.value(), AgentId.REQUIREMENTS_CATALOG.value(),
            AgentId.DESIGN_COMPONENTS.value(), AgentId.DESIGN_RISKS.value(), AgentId.DESIGN_TASK_PLAN.value(),
            AgentId.TRACEABILITY.value());

    private FactoryRoute() {
    }

    static Route next(RunBoard board, RunLimits limits, ProjectCatalog projects) {
        Objects.requireNonNull(board, "board");
        Objects.requireNonNull(limits, "limits");
        Objects.requireNonNull(projects, "projects");
        Optional<String> requirements = board.requirements();
        if (requirements.isEmpty()) {
            return Route.to(ESCALATE, "no-requirements");
        }
        List<RecordedAttempt> verdicts = verdicts(board);
        if (verdicts.isEmpty()) {
            return readiness(board, 1, requirements.get(), projects);
        }
        int round = verdicts.size();
        RecordedAttempt verdictAttempt = verdicts.getLast();
        ReadinessVerdict verdict = board.output(verdictAttempt, ReadinessVerdict.class);
        return switch (verdict.status()) {
            case READY -> designChain(board, requirements.get());
            case NEEDS_CLARIFICATION -> {
                if (round >= limits.maxClarificationRounds()) {
                    yield Route.to(ROUNDS_EXHAUSTED, "clarification-rounds");
                }
                boolean answered = board.newestSequence(MemoryId.PRIOR_QA) > verdictAttempt.entry().sequence();
                yield answered ? readiness(board, round + 1, requirements.get(), projects)
                        : Route.to(AWAIT_ANSWERS, RunState.AWAITING_ANSWERS);
            }
            case null -> Route.to(ESCALATE, "unknown-verdict");
        };
    }

    /** The recorded verdict of each readiness round, in the order the rounds ran. */
    static List<RecordedAttempt> verdicts(RunBoard board) {
        List<RecordedAttempt> verdicts = new ArrayList<>();
        for (int round = 1;; round++) {
            Optional<RecordedAttempt> done = board.succeeded(StepKey.of(AgentId.READINESS, round));
            if (done.isEmpty()) {
                return verdicts;
            }
            verdicts.add(done.get());
        }
    }

    private static Route readiness(RunBoard board, int round, String requirements, ProjectCatalog projects) {
        String clientId = board.clientId().orElse("");
        String text = clientId.isEmpty() ? requirements : header(board, clientId, projects) + "\n\n" + requirements;
        return new Step<>(StepKey.of(AgentId.READINESS, round), AgentId.READINESS,
                new RequirementsDocument(text), RequirementsDocument.class, ReadinessVerdict.class).route();
    }

    /**
     * The client id and the repositories mapped to it, so the judge reads them in its message
     * rather than having to call the client server for them.
     */
    private static String header(RunBoard board, String clientId, ProjectCatalog projects) {
        StringBuilder header = new StringBuilder("Client id: ").append(clientId);
        List<Found> mapped = projects.projects(board.view());
        if (!mapped.isEmpty()) {
            header.append("\nRepositories for this client:");
            mapped.forEach(found -> header.append('\n').append(found.url()));
        }
        return header.toString();
    }

    private static Route designChain(RunBoard board, String requirements) {
        RequirementsDocument document = new RequirementsDocument(requirements);
        if (board.succeeded(StepKey.of(AgentId.REQUIREMENTS_CATALOG, 1)).isEmpty()) {
            return step(AgentId.REQUIREMENTS_CATALOG, document, RequirementsDocument.class, CatalogDraft.class);
        }
        Optional<RecordedAttempt> components = board.succeeded(StepKey.of(AgentId.DESIGN_COMPONENTS, 1));
        if (components.isEmpty()) {
            return step(AgentId.DESIGN_COMPONENTS, document, RequirementsDocument.class, ComponentDraft.class);
        }
        if (board.succeeded(StepKey.of(AgentId.DESIGN_RISKS, 1)).isEmpty()) {
            return step(AgentId.DESIGN_RISKS, document, RequirementsDocument.class, RiskList.class);
        }
        RequirementsAndDraft drafted = new RequirementsAndDraft(requirements,
                board.output(components.get(), ComponentDraft.class));
        if (board.succeeded(StepKey.of(AgentId.DESIGN_TASK_PLAN, 1)).isEmpty()) {
            return step(AgentId.DESIGN_TASK_PLAN, drafted, RequirementsAndDraft.class, TaskPlan.class);
        }
        if (board.succeeded(StepKey.of(AgentId.TRACEABILITY, 1)).isEmpty()) {
            return step(AgentId.TRACEABILITY, drafted, RequirementsAndDraft.class, TraceabilityReport.class);
        }
        return Route.to(COMPLETE, "");
    }

    private static <I, O> Route step(AgentId agent, I input, Class<I> inputType, Class<O> outputType) {
        return new Step<>(StepKey.of(agent, 1), agent, input, inputType, outputType).route();
    }

    /** The node a run goes to and why, and for a step node the step it runs. */
    record Route(String node, String reason, @Nullable Step<?, ?> step) {

        static Route to(String node, String reason) {
            return new Route(node, reason, null);
        }
    }

    /** An agent's step, on the input the board gives it. */
    record Step<I, O>(StepKey key, AgentId agent, I input, Class<I> inputType, Class<O> outputType) {

        Route route() {
            return new Route(this.agent.value(), "", this);
        }
    }
}
