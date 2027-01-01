package com.davidparry.factory.adapter.graph;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.route.RouteRules;
import com.davidparry.factory.domain.agent.HumanOutcome;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.delivery.DeliveryBrief;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.design.ComponentBrief;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.design.DesignReviewBrief;
import com.davidparry.factory.domain.design.RequirementsAndDraft;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TaskPlanBrief;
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
import com.davidparry.factory.domain.testing.ArchitectureReview;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ReviewBrief;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.TestSetupPlan;
import com.davidparry.factory.domain.testing.TestingBrief;

/**
 * Where a run on the graph goes next, read from its board alone, so a pass resumed from any
 * checkpoint, or from none, goes where the board says. The architecture survey reads the
 * repository before the requirements are refined. The readiness agent then judges them, under the
 * work's client id, the repositories mapped to it and that picture, the run waits for answers
 * while they need clarification, the catalog agent writes their acceptance criteria, then the
 * design steps and traceability run, the design review reads them against the requirements and the
 * product, then the technical design is written against the application the run points at, then
 * the testing steps set up each checkout's tests, write its scenarios and write unit tests that fail
 * for the code still missing, the architecture review reads them against the requirements, the
 * design and the code, and the run completes. Every step works from the requirements on the board,
 * and the task plan, traceability, the design review and the technical design also from the newest
 * component draft their answers are checked against. A clarification round is a wait for a prior-qa
 * entry newer than the verdict, not a step.
 *
 * <ul>
 * <li>No requirements: escalate with {@code no-requirements}.</li>
 * <li>No architecture survey yet, and no unanswered clarification: {@code architecture.survey#1}.</li>
 * <li>No readiness verdict yet: {@code readiness#1}.</li>
 * <li>READY: {@code requirements.catalog}, then {@code design.components}, {@code design.risks},
 * {@code design.task-plan}, then {@code traceability}, then {@code architecture.design-review}, then
 * {@code design.technical} once a design review approves, then {@code tests.setup}, then
 * {@code tests.scenarios}, {@code tests.unit} and {@code architecture.review}, then complete once a
 * review approves. Design runs only after the catalog step has succeeded. When the facts the setup
 * step recorded name no unit the factory tests, as for a run with no checkout or with no Maven or
 * Gradle unit, the run completes after setup; the reason stays in those facts.</li>
 * <li>A design review that asks for changes: round r+1 of {@code design.components} when a finding is
 * about a component, round r+1 of {@code design.task-plan} and {@code traceability}, then round r+1
 * of the design review. On the last round, which {@code max-design-review-rounds} sets, a person
 * decides; a design review no person approved there has spent the rounds, with
 * {@code design-review-rounds}.</li>
 * <li>A review that asks for changes: round r+1 of {@code tests.scenarios} when a finding is about a
 * scenario, round r+1 of {@code tests.unit}, then round r+1 of the review. On the last round, which
 * {@code max-review-rounds} sets, a person decides; a review no person approved there has spent the
 * rounds, with {@code review-rounds}.</li>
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

    /** Why a run whose last review still asks for changes, and no person approved, has spent its rounds. */
    static final String REVIEW_ROUNDS = "review-rounds";

    /** Why a run whose last design review still asks for changes, and no person approved, has spent its rounds. */
    static final String DESIGN_REVIEW_ROUNDS = "design-review-rounds";

    static final String ESCALATE = "escalate";

    static final String COMPLETE = "complete";

    /**
     * The step nodes, one per agent, in the order a run reaches them. The security checkpoints share
     * {@code security.review} and the selection shares {@code architecture.select}.
     */
    static final List<String> STEPS = com.davidparry.factory.domain.route.RouteSteps.NAMES;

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
        if (AssuredRoute.on(board)) {
            Optional<Route> baseline = AssuredRoute.gate(board, SecurityReport.BASELINE, 1,
                    "The architecture survey of this repository:\n" + architecture(board).orElse("(none recorded)"));
            if (baseline.isPresent()) {
                return baseline.get();
            }
        }
        if (verdicts.isEmpty()) {
            return readiness(board, 1, requirements.get(), projects);
        }
        ReadinessVerdict verdict = board.output(verdicts.getLast(), ReadinessVerdict.class);
        return switch (verdict.status()) {
            case READY -> designChain(board, limits, requirements.get());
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

    /**
     * The design steps, in rounds the design review closes. Round 1 drafts the components, lists the
     * risks, plans the tasks, traces the draft and reviews it. An approved review goes on to the
     * technical design. One that asks for changes sends the next round back to the components when a
     * finding is about one, and to the task plan otherwise; the risks run once and cite the
     * requirements or the first component draft. Each step a round sends back is given its own
     * output from the round it replaces and what the review found in it, and the task plan its
     * earlier plan whenever it runs again. The
     * last round's review a person decides: once they approve, the technical design is written, and
     * without a person to ask, the rounds are spent. Once the technical design is written, the design
     * is done.
     */
    private static Route designChain(RunBoard board, RunLimits limits, String requirements) {
        StringBuilder current = new StringBuilder(withArchitecture(board, requirements));
        board.requirementRevisions().forEach(revision -> current.append("\n\n").append(revision.instruction()));
        String story = current.toString();
        if (board.succeeded(StepKey.of(AgentId.REQUIREMENTS_CATALOG, 1)).isEmpty()) {
            return step(AgentId.REQUIREMENTS_CATALOG, catalogTask(board, requirements), RequirementsDocument.class,
                    CatalogDraft.class);
        }
        if (board.succeeded(StepKey.of(AgentId.DESIGN_COMPONENTS, 1)).isEmpty()) {
            String asked = AssuredRoute.on(board) ? story + "\n\n" + AssuredRoute.ASK_OPTIONS : story;
            return step(AgentId.DESIGN_COMPONENTS, new ComponentBrief(asked), ComponentBrief.class,
                    ComponentDraft.class);
        }
        if (AssuredRoute.on(board)) {
            Optional<Route> selecting = AssuredRoute.selection(board, story, draft(board, 1));
            if (selecting.isPresent()) {
                return selecting.get();
            }
        }
        Optional<RecordedAttempt> risks = board.succeeded(StepKey.of(AgentId.DESIGN_RISKS, 1));
        if (risks.isEmpty()) {
            String riskBrief = new RequirementsAndDraft(story, draft(board, 1)).render();
            return step(AgentId.DESIGN_RISKS, new RequirementsDocument(riskBrief), RequirementsDocument.class,
                    RiskList.class);
        }
        Optional<RecordedAttempt> technical = board.succeeded(StepKey.of(AgentId.DESIGN_TECHNICAL, 1));
        if (technical.isPresent()) {
            return testChain(board, limits, story, board.output(technical.get(), TechnicalDesign.class));
        }
        int round = 1;
        DesignReview sentBack = null;
        for (Optional<RecordedAttempt> review = board.succeeded(StepKey.of(AgentId.ARCHITECTURE_DESIGN_REVIEW, round));
                review.isPresent(); review = board.succeeded(StepKey.of(AgentId.ARCHITECTURE_DESIGN_REVIEW, ++round))) {
            sentBack = board.output(review.get(), DesignReview.class);
            if (sentBack.approved()) {
                return assuredDesign(board, story, round);
            }
            if (sentBack.last() || round >= limits.maxDesignReviewRounds()) {
                return approved(board, review.get()) ? assuredDesign(board, story, round)
                        : Route.to(ROUNDS_EXHAUSTED, DESIGN_REVIEW_ROUNDS);
            }
        }
        int previous = round - 1;
        if (sentBack != null && AgentId.DESIGN_COMPONENTS.equals(designSentTo(sentBack))
                && board.succeeded(StepKey.of(AgentId.DESIGN_COMPONENTS, round)).isEmpty()) {
            return step(AgentId.DESIGN_COMPONENTS, round, new ComponentBrief(story, draft(board, previous),
                    found(sentBack, previous, DesignReview.COMPONENT)), ComponentBrief.class, ComponentDraft.class);
        }
        ComponentDraft draft = draft(board, round);
        Optional<RecordedAttempt> plan = board.succeeded(StepKey.of(AgentId.DESIGN_TASK_PLAN, round));
        if (plan.isEmpty()) {
            TaskPlanBrief brief = sentBack == null ? new TaskPlanBrief(story, draft)
                    : new TaskPlanBrief(story, draft, board.output(newest(board, AgentId.DESIGN_TASK_PLAN, previous)
                            .orElseThrow(), TaskPlan.class), found(sentBack, previous, DesignReview.TASK));
            return step(AgentId.DESIGN_TASK_PLAN, round, brief, TaskPlanBrief.class, TaskPlan.class);
        }
        if (board.succeeded(StepKey.of(AgentId.TRACEABILITY, round)).isEmpty()) {
            return step(AgentId.TRACEABILITY, round, new RequirementsAndDraft(story, draft), RequirementsAndDraft.class,
                    TraceabilityReport.class);
        }
        return step(AgentId.ARCHITECTURE_DESIGN_REVIEW, round, new DesignReviewBrief(story, draft,
                board.output(risks.get(), RiskList.class), board.output(plan.get(), TaskPlan.class),
                sentBack == null ? List.of() : found(sentBack, previous, null)), DesignReviewBrief.class,
                DesignReview.class);
    }

    /** The design checkpoint, then {@code onward}; a run that is not assured goes straight on. */
    private static Route assuredDesign(RunBoard board, String story, int round) {
        Route onward = technical(board, story, round);
        if (!AssuredRoute.on(board)) {
            return onward;
        }
        ComponentDraft draft = draft(board, round);
        TaskPlan plan = board.output(board.succeeded(StepKey.of(AgentId.DESIGN_TASK_PLAN, round)).orElseThrow(),
                TaskPlan.class);
        return AssuredRoute.gate(board, SecurityReport.DESIGN, round, designSubject(story, draft, plan)).orElse(onward);
    }

    private static String designSubject(String story, ComponentDraft draft, TaskPlan plan) {
        return new DesignReviewBrief(story, draft, new RiskList(List.of()), plan, List.of()).render();
    }

    /** The technical design, on the draft of the round whose review closed the design, and told every design finding. */
    private static Route technical(RunBoard board, String story, int round) {
        return step(AgentId.DESIGN_TECHNICAL, new RequirementsAndDraft(story, draft(board, round),
                designFindings(board).stream().map(DesignFinding::note).toList()), RequirementsAndDraft.class,
                TechnicalDesign.class);
    }

    /** The newest component draft up to {@code round}, since a round the review sent back to the task plan drafts none. */
    private static ComponentDraft draft(RunBoard board, int round) {
        ComponentDraft written = board.output(newest(board, AgentId.DESIGN_COMPONENTS, round).orElseThrow(),
                ComponentDraft.class);
        return AssuredRoute.on(board) ? AssuredRoute.chosen(board, written) : written;
    }

    /**
     * What the review of {@code round} found, as the notes of the step it sends back: the findings about
     * {@code target}, or all of them for a null target, which the next review checks were taken up.
     */
    private static List<String> found(DesignReview review, int round, @Nullable String target) {
        return review.findings().stream().filter(finding -> target == null || target.equals(finding.target()))
                .map(finding -> "The design review of round " + round + " found " + finding.note()).toList();
    }

    /** The step a design review that asks for changes sends the run back to: the components when a finding is about one. */
    static AgentId designSentTo(DesignReview review) {
        return review.components() ? AgentId.DESIGN_COMPONENTS : AgentId.DESIGN_TASK_PLAN;
    }

    /** The step a review of the tests that asks for changes sends the run back to: the scenarios when a finding is about one. */
    static AgentId testSentTo(ArchitectureReview review) {
        return review.scenarios() ? AgentId.TESTS_SCENARIOS : AgentId.TESTS_UNIT;
    }

    /**
     * Every finding of the design review rounds, oldest first. A finding of a round another round
     * followed was changed in that round; one of the last round a person let stand, since the design
     * goes on from a review that asks for changes only once a person approves it.
     */
    static List<DesignFinding> designFindings(RunBoard board) {
        List<DesignFinding> found = new ArrayList<>();
        Optional<RecordedAttempt> review = board.succeeded(StepKey.of(AgentId.ARCHITECTURE_DESIGN_REVIEW, 1));
        for (int round = 1; review.isPresent(); round++) {
            Optional<RecordedAttempt> next = board.succeeded(StepKey.of(AgentId.ARCHITECTURE_DESIGN_REVIEW, round + 1));
            int at = round;
            board.output(review.get(), DesignReview.class).findings()
                    .forEach(finding -> found.add(new DesignFinding(at, finding, next.isEmpty())));
            review = next;
        }
        return List.copyOf(found);
    }

    /** A finding of the design review of {@code round}, and whether a person let it stand rather than the next round changing the design. */
    record DesignFinding(int round, DesignReview.Finding finding, boolean letStand) {

        /** The finding as the technical design and the review of the tests are told it. */
        String note() {
            return "The design review of round " + this.round + " found " + this.finding.note()
                    + (this.letStand ? " A person let it stand." : " Round " + (this.round + 1)
                            + " changed the design for it.");
        }

        /** The finding as the technical design's review section lists it. */
        String line() {
            return "Design round " + this.round + (this.letStand ? ", let stand by a person: " : ": ")
                    + this.finding.note();
        }
    }

    /**
     * The testing steps, on the requirements, and after the setup step, which chooses recipes from the
     * facts alone, on the technical design too, in rounds the architecture review closes. Round r
     * writes the scenarios, writes the unit tests on the newest draft and reviews them. An approved
     * review opens delivery if there is work. A test finding sends the next round back to the scenarios
     * when a finding is about one, and to the unit tests otherwise, until the last round, whose review
     * a person decides: once they approve, delivery opens, and without a person to ask, the rounds
     * are spent. The pass adds the newest facts and its notes to each brief, and to the later steps'
     * the requirements this run wrote.
     */
    private static Route testChain(RunBoard board, RunLimits limits, String requirements, TechnicalDesign design) {
        if (board.succeeded(StepKey.of(AgentId.TESTS_SETUP, 1)).isEmpty()) {
            return step(AgentId.TESTS_SETUP, new TestingBrief(requirements, List.of(), null, ProjectFacts.none(),
                    null, List.of()), TestingBrief.class, TestSetupPlan.class);
        }
        if (ProjectFacts.newest(board.view()).testable().isEmpty()) {
            return AssuredRoute.accept(board, "", "No unit the factory tests.");
        }
        int round = 1;
        AgentId sentBack = AgentId.TESTS_SCENARIOS;
        for (Optional<RecordedAttempt> review = board.succeeded(StepKey.of(AgentId.ARCHITECTURE_REVIEW, round));
                review.isPresent(); review = board.succeeded(StepKey.of(AgentId.ARCHITECTURE_REVIEW, ++round))) {
            ArchitectureReview checked = board.output(review.get(), ArchitectureReview.class);
            if (checked.approved() || approved(board, review.get())) {
                ScenarioDraft scenarios = board.output(newest(board, AgentId.TESTS_SCENARIOS, round).orElseThrow(),
                        ScenarioDraft.class);
                RedTests tests = board.output(board.succeeded(StepKey.of(AgentId.TESTS_UNIT, round)).orElseThrow(),
                        RedTests.class);
                if (scenarios.features().isEmpty() && tests.files().isEmpty()) {
                    return AssuredRoute.accept(board, "", "Nothing was written to implement.");
                }
                DeliveryRoute.Next next = DeliveryRoute.next(board, limits, review.get().entry().sequence(),
                        new DeliveryBrief(requirements, design, scenarios, tests, List.of(),
                                ProjectFacts.newest(board.view()), List.of(), checked.redFingerprint(), null, null));
                if (next.route() != null) {
                    return next.route();
                }
                if (round >= limits.maxReviewRounds()) {
                    return Route.to(ROUNDS_EXHAUSTED, REVIEW_ROUNDS);
                }
                sentBack = next.testBlocker().target() == DevelopmentDraft.Target.SCENARIO
                        ? AgentId.TESTS_SCENARIOS : AgentId.TESTS_UNIT;
            }
            else {
                if (checked.last() || round >= limits.maxReviewRounds()) {
                    return Route.to(ROUNDS_EXHAUSTED, REVIEW_ROUNDS);
                }
                sentBack = testSentTo(checked);
            }
        }
        if (AgentId.TESTS_SCENARIOS.equals(sentBack)
                && board.succeeded(StepKey.of(AgentId.TESTS_SCENARIOS, round)).isEmpty()) {
            return step(AgentId.TESTS_SCENARIOS, round, new TestingBrief(requirements, List.of(), design,
                    ProjectFacts.none(), new ScenarioDraft(List.of()), List.of()), TestingBrief.class,
                    ScenarioDraft.class);
        }
        ScenarioDraft draft = board.output(newest(board, AgentId.TESTS_SCENARIOS, round).orElseThrow(),
                ScenarioDraft.class);
        Optional<RecordedAttempt> unit = board.succeeded(StepKey.of(AgentId.TESTS_UNIT, round));
        if (unit.isEmpty()) {
            return step(AgentId.TESTS_UNIT, round, new TestingBrief(requirements, List.of(), design,
                    ProjectFacts.none(), draft, List.of()), TestingBrief.class, RedTests.class);
        }
        return step(AgentId.ARCHITECTURE_REVIEW, round, new ReviewBrief(requirements, List.of(), design,
                ProjectFacts.none(), draft, board.output(unit.get(), RedTests.class), "", List.of()),
                ReviewBrief.class, ArchitectureReview.class);
    }

    /** The success of {@code agent}'s newest round up to {@code round}, since a round the review did not send back has none. */
    private static Optional<RecordedAttempt> newest(RunBoard board, AgentId agent, int round) {
        for (int at = round; at > 1; at--) {
            Optional<RecordedAttempt> done = board.succeeded(StepKey.of(agent, at));
            if (done.isPresent()) {
                return done;
            }
        }
        return board.succeeded(StepKey.of(agent, 1));
    }

    /** Whether a person approved the review at {@code review}, which its pack's rule asked them about. */
    static boolean approved(RunBoard board, RecordedAttempt review) {
        long sequence = review.entry().sequence();
        return board.humanRequests().stream().filter(request -> request.attempt() == sequence)
                .reduce((older, newer) -> newer)
                .flatMap(request -> board.decision(request.id()))
                .filter(decision -> HumanOutcome.APPROVE.code().equals(decision.outcome()))
                .isPresent();
    }

    private static <I, O> Route step(AgentId agent, I input, Class<I> inputType, Class<O> outputType) {
        return step(agent, 1, input, inputType, outputType);
    }

    private static <I, O> Route step(AgentId agent, int round, I input, Class<I> inputType, Class<O> outputType) {
        return new Step<>(StepKey.of(agent, round), agent, input, inputType, outputType).route();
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
