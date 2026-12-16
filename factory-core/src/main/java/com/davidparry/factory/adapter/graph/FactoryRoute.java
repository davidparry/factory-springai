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
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.ArchitectureSurvey;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.ProjectCatalog;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RepositoryUrls.Found;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.domain.run.HumanGate;
import com.davidparry.factory.domain.run.RecordedAttempt;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;

/**
 * Where a run on the graph goes next, read from its board alone, so a pass resumed from any
 * checkpoint, or from none, goes where the board says. The architecture survey reads the
 * repository before the requirements are refined. The readiness agent then judges them, under the
 * work's client id, the repositories mapped to it and that picture, the run waits for answers
 * while they need clarification, the catalog agent writes their acceptance criteria, then the
 * design steps and traceability run, then the technical design is written against the application
 * the run points at, and the run completes. Every step works from the requirements
 * on the board, and the task plan and traceability also from the component draft their answers are
 * checked against. A clarification round is a wait for a prior-qa entry newer than the verdict,
 * not a step.
 *
 * <ul>
 * <li>No requirements: escalate with {@code no-requirements}.</li>
 * <li>No architecture survey yet, and no unanswered clarification: {@code architecture.survey#1}.</li>
 * <li>No readiness verdict yet: {@code readiness#1}.</li>
 * <li>READY: {@code requirements.catalog}, then {@code design.components}, {@code design.risks},
 * {@code design.task-plan}, then {@code traceability}, then {@code design.technical}, then complete.
 * Design runs only after the catalog step has succeeded. The technical design is the last step.</li>
 * <li>NEEDS_CLARIFICATION: wait for answers; answers newer than the verdict start the survey again
 * when it has not succeeded, and otherwise the next readiness round; a verdict on the last allowed
 * round has run out of rounds.</li>
 * <li>A verdict without a status: escalate with {@code unknown-verdict}.</li>
 * </ul>
 */
final class FactoryRoute {

    static final String AWAIT_ANSWERS = "await-answers";

    /** Where a run waits for a person's decision; {@link HumanGate} routes there, never the board alone. */
    static final String AWAIT_PERSON = "await-person";

    static final String ROUNDS_EXHAUSTED = "rounds-exhausted";

    static final String ESCALATE = "escalate";

    static final String COMPLETE = "complete";

    /** The step nodes, one per agent, in the order a run reaches them. */
    static final List<String> STEPS = List.of(AgentId.ARCHITECTURE_SURVEY.value(), AgentId.READINESS.value(),
            AgentId.REQUIREMENTS_CATALOG.value(), AgentId.DESIGN_COMPONENTS.value(), AgentId.DESIGN_RISKS.value(),
            AgentId.DESIGN_TASK_PLAN.value(), AgentId.TRACEABILITY.value(), AgentId.DESIGN_TECHNICAL.value());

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
        if (!surveyed(board)) {
            if (!verdicts.isEmpty() && waiting(board, limits, verdicts)) {
                return clarification(board, limits, verdicts, requirements.get(), projects);
            }
            return step(AgentId.ARCHITECTURE_SURVEY, ArchitectureSurvey.WHEN_THE_STEP_RUNS, ArchitectureSurvey.class,
                    ArchitectureBrief.class);
        }
        if (verdicts.isEmpty()) {
            return readiness(board, 1, requirements.get(), projects);
        }
        ReadinessVerdict verdict = board.output(verdicts.getLast(), ReadinessVerdict.class);
        return switch (verdict.status()) {
            case READY -> designChain(board, requirements.get());
            case NEEDS_CLARIFICATION -> clarification(board, limits, verdicts, requirements.get(), projects);
            case null -> Route.to(ESCALATE, "unknown-verdict");
        };
    }

    private static boolean surveyed(RunBoard board) {
        return board.succeeded(StepKey.of(AgentId.ARCHITECTURE_SURVEY, 1)).isPresent();
    }

    /** Whether the newest verdict is still waiting on an answer, or the rounds are already spent. */
    private static boolean waiting(RunBoard board, RunLimits limits, List<RecordedAttempt> verdicts) {
        ReadinessVerdict verdict = board.output(verdicts.getLast(), ReadinessVerdict.class);
        if (verdict.status() != ReadinessStatus.NEEDS_CLARIFICATION) {
            return false;
        }
        if (verdicts.size() >= limits.maxClarificationRounds()) {
            return true;
        }
        return board.newestSequence(MemoryId.PRIOR_QA) <= verdicts.getLast().entry().sequence();
    }

    private static Route clarification(RunBoard board, RunLimits limits, List<RecordedAttempt> verdicts,
            String requirements, ProjectCatalog projects) {
        int round = verdicts.size();
        RecordedAttempt verdictAttempt = verdicts.getLast();
        if (round >= limits.maxClarificationRounds()) {
            return Route.to(ROUNDS_EXHAUSTED, "clarification-rounds");
        }
        boolean answered = board.newestSequence(MemoryId.PRIOR_QA) > verdictAttempt.entry().sequence();
        if (!answered) {
            return Route.to(AWAIT_ANSWERS, RunState.AWAITING_ANSWERS);
        }
        return readiness(board, round + 1, requirements, projects);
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
        String story = withArchitecture(board, requirements);
        String clientId = board.clientId().orElse("");
        String text = clientId.isEmpty() ? story : header(board, clientId, projects) + "\n\n" + story;
        return new Step<>(StepKey.of(AgentId.READINESS, round), AgentId.READINESS,
                new RequirementsDocument(text), RequirementsDocument.class, ReadinessVerdict.class).route();
    }

    /** The survey's picture ahead of the requirements, when this run recorded one. */
    private static String withArchitecture(RunBoard board, String requirements) {
        return architecture(board).map(narrative -> narrative + "\n\n" + requirements).orElse(requirements);
    }

    /**
     * The catalog's task: the survey's picture alone, since the catalog reads the request from memory
     * and a second copy passes for a requirement already in the catalog. With no picture, the request,
     * which the planner then leaves out of memory.
     */
    private static RequirementsDocument catalogTask(RunBoard board, String requirements) {
        return new RequirementsDocument(architecture(board).orElse(requirements));
    }

    /** The survey's picture of the repository, when this run recorded one that says anything. */
    private static Optional<String> architecture(RunBoard board) {
        return board.succeeded(StepKey.of(AgentId.ARCHITECTURE_SURVEY, 1))
                .map(survey -> board.output(survey, ArchitectureBrief.class).narrative().strip())
                .filter(narrative -> !narrative.isEmpty());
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
        String story = withArchitecture(board, requirements);
        RequirementsDocument document = new RequirementsDocument(story);
        if (board.succeeded(StepKey.of(AgentId.REQUIREMENTS_CATALOG, 1)).isEmpty()) {
            return step(AgentId.REQUIREMENTS_CATALOG, catalogTask(board, requirements), RequirementsDocument.class,
                    CatalogDraft.class);
        }
        Optional<RecordedAttempt> components = board.succeeded(StepKey.of(AgentId.DESIGN_COMPONENTS, 1));
        if (components.isEmpty()) {
            return step(AgentId.DESIGN_COMPONENTS, document, RequirementsDocument.class, ComponentDraft.class);
        }
        if (board.succeeded(StepKey.of(AgentId.DESIGN_RISKS, 1)).isEmpty()) {
            return step(AgentId.DESIGN_RISKS, document, RequirementsDocument.class, RiskList.class);
        }
        RequirementsAndDraft drafted = new RequirementsAndDraft(story,
                board.output(components.get(), ComponentDraft.class));
        if (board.succeeded(StepKey.of(AgentId.DESIGN_TASK_PLAN, 1)).isEmpty()) {
            return step(AgentId.DESIGN_TASK_PLAN, drafted, RequirementsAndDraft.class, TaskPlan.class);
        }
        if (board.succeeded(StepKey.of(AgentId.TRACEABILITY, 1)).isEmpty()) {
            return step(AgentId.TRACEABILITY, drafted, RequirementsAndDraft.class, TraceabilityReport.class);
        }
        if (board.succeeded(StepKey.of(AgentId.DESIGN_TECHNICAL, 1)).isEmpty()) {
            return step(AgentId.DESIGN_TECHNICAL, drafted, RequirementsAndDraft.class, TechnicalDesign.class);
        }
        return Route.to(COMPLETE, "");
    }

    private static <I, O> Route step(AgentId agent, I input, Class<I> inputType, Class<O> outputType) {
        return new Step<>(StepKey.of(agent, 1), agent, input, inputType, outputType).route();
    }

    /**
     * The node a run goes to and why, for a step node the step it runs, and for a route the
     * {@link HumanGate} chose the stop it holds the run at or ends it with.
     */
    record Route(String node, String reason, @Nullable Step<?, ?> step, HumanGate.@Nullable Stop stop) {

        static Route to(String node, String reason) {
            return new Route(node, reason, null, null);
        }

        /** To a person while {@code stop} waits for one, and to escalate, ending the run with it, otherwise. */
        static Route held(HumanGate.Stop stop) {
            return new Route(stop.status() == RunStatus.WAITING ? AWAIT_PERSON : ESCALATE, stop.reason(), null, stop);
        }
    }

    /** An agent's step, on the input the board gives it. */
    record Step<I, O>(StepKey key, AgentId agent, I input, Class<I> inputType, Class<O> outputType) {

        Route route() {
            return new Route(this.agent.value(), "", this, null);
        }
    }
}
