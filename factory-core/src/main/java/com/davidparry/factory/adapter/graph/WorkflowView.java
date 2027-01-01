package com.davidparry.factory.adapter.graph;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.delivery.DeliveryReview;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ProjectCatalog;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.RecordedAttempt;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.SessionIndex;
import com.davidparry.factory.domain.testing.ArchitectureReview;

/**
 * A run's workflow as a graph someone can look at: the nodes {@link FactoryRoute} routes between,
 * the node the run is on, the state of every other node, and the attempts each step recorded. It
 * only reads, so looking at a run changes nothing about it.
 *
 * <p>The node a run is on is the node its board routes to, which is the step running now, the
 * {@code await-answers} node while it waits for answers, the {@code await-person} node while its
 * newest request is undecided, or the node it ended on. The nodes that prepare a wait are not drawn,
 * since a run never stays on one. The run's status says what that node is doing: {@code active}
 * while a pass drives it, {@code waiting} while it needs a person, {@code done} when the run
 * completed, and {@code failed} when it stopped there. Every step behind it is {@code done} when it
 * succeeded and {@code failed} when it only ever failed; every node ahead of it is {@code pending}.
 *
 * <p>The review nodes also carry their rounds: each round's verdict and findings, and the step
 * it sent the run back to, which the route's own helpers name.
 */
public final class WorkflowView {

    /** Where a run begins, before any step has run. It is drawn, and no step runs on it. */
    public static final String START = "start";

    static final String ACTIVE = "active";

    static final String WAITING = "waiting";

    static final String DONE = "done";

    static final String FAILED = "failed";

    static final String PENDING = "pending";

    /**
     * The repositories mapped to a client only change the text the judge is sent, never the node a
     * run goes to, so the view routes without asking the client server for them.
     */
    private static final ProjectCatalog NO_PROJECTS = board -> List.of();

    private static final Map<String, String> DELIVERY_TITLES = Map.of(
            AgentId.DEVELOPMENT_IMPLEMENT.value(), "Implement change",
            AgentId.DEVELOPMENT_VALIDATE.value(), "Validate change",
            AgentId.BUILD_CHECK.value(), "Check build",
            AgentId.ARCHITECTURE_DELIVERY_REVIEW.value(), "Delivery review");

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final RunLimits limits;

    public WorkflowView(MemoryStore memory, MemoryCodec codec, RunLimits limits) {
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.limits = Objects.requireNonNull(limits, "limits");
    }

    /**
     * The graph every run walks: the start, one node per step in {@link FactoryRoute#STEPS}, and
     * the five nodes a run can stop on. The edges are the routes {@link FactoryRoute} and the
     * {@link com.davidparry.factory.domain.run.HumanGate} take, including the design review's back to
     * the components and the task plan, a later round's from the components past the risks, and the
     * test review's back to the scenarios and the unit tests, and delivery's back to the tests or
     * implementation. Any step's pack may ask a person, so every step has a route to the person's
     * wait and back.
     */
    public static Shape shape() {
        List<Node> nodes = new ArrayList<>();
        nodes.add(new Node(START, "control", "Start"));
        FactoryRoute.STEPS.forEach(step -> nodes.add(new Node(step, "step", DELIVERY_TITLES.getOrDefault(step, step))));
        nodes.add(new Node(FactoryRoute.AWAIT_ANSWERS, "control", "Waiting for answers"));
        nodes.add(new Node(FactoryRoute.AWAIT_PERSON, "control", "Waiting for a person"));
        nodes.add(new Node(FactoryRoute.ROUNDS_EXHAUSTED, "control", "Rounds spent"));
        nodes.add(new Node(FactoryRoute.ESCALATE, "control", "Escalated"));
        nodes.add(new Node(FactoryRoute.COMPLETE, "control", "Complete"));
        String survey = AgentId.ARCHITECTURE_SURVEY.value();
        String security = AgentId.SECURITY_REVIEW.value();
        String readiness = AgentId.READINESS.value();
        List<Edge> edges = new ArrayList<>();
        edges.add(new Edge(START, survey, "requirements posted"));
        edges.add(new Edge(START, FactoryRoute.ESCALATE, "no requirements"));
        edges.add(new Edge(survey, security, "survey recorded"));
        edges.add(new Edge(security, readiness, "baseline accepted"));
        edges.add(new Edge(security, FactoryRoute.ESCALATE, "a critical finding"));
        edges.add(new Edge(readiness, FactoryRoute.AWAIT_ANSWERS, "needs clarification"));
        edges.add(new Edge(FactoryRoute.AWAIT_ANSWERS, readiness, "answer posted"));
        edges.add(new Edge(readiness, FactoryRoute.ROUNDS_EXHAUSTED, "rounds spent"));
        edges.add(new Edge(readiness, FactoryRoute.ESCALATE, "no verdict"));
        edges.add(new Edge(readiness, AgentId.REQUIREMENTS_CATALOG.value(), "ready"));
        String catalog = AgentId.REQUIREMENTS_CATALOG.value();
        String review = AgentId.ARCHITECTURE_REVIEW.value();
        for (int index = FactoryRoute.STEPS.indexOf(catalog); index < FactoryRoute.STEPS.indexOf(review); index++) {
            edges.add(new Edge(FactoryRoute.STEPS.get(index), FactoryRoute.STEPS.get(index + 1), ""));
        }
        edges.add(new Edge(AgentId.TESTS_SETUP.value(), security, "no unit to test"));
        edges.add(new Edge(security, FactoryRoute.COMPLETE, "acceptance passed"));
        String designReview = AgentId.ARCHITECTURE_DESIGN_REVIEW.value();
        String select = AgentId.ARCHITECTURE_SELECT.value();
        edges.add(new Edge(AgentId.DESIGN_COMPONENTS.value(), select, "options proposed"));
        edges.add(new Edge(select, AgentId.DESIGN_RISKS.value(), "option chosen"));
        edges.add(new Edge(select, FactoryRoute.AWAIT_PERSON, "a high risk tier confirms"));
        edges.add(new Edge(select, FactoryRoute.ESCALATE, "no acceptable option"));
        edges.add(new Edge(designReview, security, "design approved"));
        edges.add(new Edge(security, AgentId.DESIGN_TECHNICAL.value(), "design checkpoint passed"));
        edges.add(new Edge(AgentId.DESIGN_COMPONENTS.value(), AgentId.DESIGN_TASK_PLAN.value(), "later rounds"));
        edges.add(new Edge(designReview, AgentId.DESIGN_COMPONENTS.value(), "a component finding"));
        edges.add(new Edge(designReview, AgentId.DESIGN_TASK_PLAN.value(), "task findings only"));
        edges.add(new Edge(designReview, FactoryRoute.ROUNDS_EXHAUSTED, "rounds spent"));
        edges.add(new Edge(review, AgentId.TESTS_SCENARIOS.value(), "a scenario finding"));
        edges.add(new Edge(review, AgentId.TESTS_UNIT.value(), "code findings"));
        edges.add(new Edge(review, FactoryRoute.ROUNDS_EXHAUSTED, "rounds spent"));
        deliveryEdges(edges, review, security);
        for (String step : FactoryRoute.STEPS) {
            String ask = step.equals(catalog) ? "asks a person"
                    : step.equals(AgentId.DEVELOPMENT_IMPLEMENT.value()) ? "requirement needs a decision" : "";
            edges.add(new Edge(step, FactoryRoute.AWAIT_PERSON, ask));
            edges.add(new Edge(FactoryRoute.AWAIT_PERSON, step, step.equals(catalog) ? "decision or revised spec" : ""));
        }
        edges.add(new Edge(FactoryRoute.AWAIT_PERSON, FactoryRoute.ESCALATE, "rejected or expired"));
        return new Shape(List.copyOf(nodes), List.copyOf(edges));
    }

    private static void deliveryEdges(List<Edge> edges, String testReview, String security) {
        String implement = AgentId.DEVELOPMENT_IMPLEMENT.value();
        String validate = AgentId.DEVELOPMENT_VALIDATE.value();
        String build = AgentId.BUILD_CHECK.value();
        String review = AgentId.ARCHITECTURE_DELIVERY_REVIEW.value();
        edges.add(new Edge(testReview, implement, "tests approved"));
        edges.add(new Edge(implement, build, ""));
        edges.add(new Edge(build, validate, "tests passed"));
        edges.add(new Edge(validate, review, ""));
        edges.add(new Edge(review, security, "delivery approved"));
        edges.add(new Edge(AgentId.BUILD_CHECK.value(), security, "code written"));
        edges.add(new Edge(testReview, security, "no requirement to implement"));
        edges.add(new Edge(testReview, FactoryRoute.ESCALATE, "failing tests not verified"));
        edges.add(new Edge(implement, AgentId.TESTS_SCENARIOS.value(), "scenario defect"));
        edges.add(new Edge(implement, AgentId.TESTS_UNIT.value(), "unit test defect"));
        edges.add(new Edge(validate, implement, "validation requests rework"));
        edges.add(new Edge(build, implement, "build or tests failed"));
        edges.add(new Edge(review, implement, "delivery review requests rework"));
        edges.add(new Edge(build, FactoryRoute.ESCALATE, "verification unavailable"));
        for (String step : List.of(implement, validate, build, review)) {
            edges.add(new Edge(step, FactoryRoute.ROUNDS_EXHAUSTED,
                    step.equals(review) ? "delivery rounds spent" : ""));
        }
    }

    /** Every requirements session on this server, oldest first, with the node each one is on. */
    public List<Summary> list() {
        List<Summary> summaries = new ArrayList<>();
        for (SessionIndex.SessionRef session : new SessionIndex(this.memory).list()) {
            Workflow workflow = of(new WorkId(session.serverSessionId())).orElse(null);
            if (workflow != null) {
                summaries.add(new Summary(workflow.work(), session.clientId(), workflow.status(), workflow.reason(),
                        workflow.active(), workflow.activeState(), done(workflow), FactoryRoute.STEPS.size()));
            }
        }
        return List.copyOf(summaries);
    }

    /** The workflow of one work, or empty when nothing was ever written to its board. */
    public Optional<Workflow> of(WorkId work) {
        Objects.requireNonNull(work, "work");
        if (this.memory.head(work) == 0) {
            return Optional.empty();
        }
        RunBoard board = new RunBoard(this.memory, this.codec, work);
        Optional<RunState> state = board.state();
        List<RecordedAttempt> attempts = board.attempts();
        FactoryRoute.Route route = state.flatMap(WorkflowView::finishedAt)
                .orElseGet(() -> waitingForPerson(board)
                        .orElseGet(() -> FactoryRoute.next(board, this.limits, NO_PROJECTS)));
        String activeState = state.map(WorkflowView::nodeState).orElse(ACTIVE);
        List<NodeState> nodes = new ArrayList<>();
        for (Node node : shape().nodes()) {
            List<RecordedAttempt> recorded = attempts.stream()
                    .filter(item -> item.attempt().agent().equals(node.id()))
                    .toList();
            List<Attempt> made = recorded.stream().map(WorkflowView::attempt).toList();
            nodes.add(new NodeState(node.id(), node.id().equals(route.node()) ? activeState : reached(made), made,
                    rounds(board, node.id(), recorded)));
        }
        return Optional.of(new Workflow(work.value(), board.clientId().orElse(null),
                state.map(item -> item.status().code()).orElse(null), state.map(RunState::reason).orElse(null),
                route.node(), activeState, route.reason(), state.map(RunState::startedAtMillis).orElse(0L),
                state.map(RunState::updatedAtMillis).orElse(0L), board.tokensSpent(), board.stepsStarted(),
                this.memory.visible(work, MemoryId.CHECKPOINTS).size(),
                state.map(RunState::contexts).orElse(List.of()), List.copyOf(nodes)));
    }

    /**
     * A completed run does not enter delivery when it is read under newer routing rules. A failed
     * delivery can likewise stop at a recorded step even if its successful attempts would route on.
     */
    private static Optional<FactoryRoute.Route> finishedAt(RunState state) {
        return switch (state.status()) {
            case COMPLETED -> Optional.of(FactoryRoute.Route.to(FactoryRoute.COMPLETE, ""));
            case FAILED, TERMINATED -> Optional.ofNullable(state.step()).map(step -> step.split("#", 2)[0])
                    .filter(FactoryRoute.STEPS::contains).map(node -> FactoryRoute.Route.to(node, ""));
            default -> Optional.empty();
        };
    }

    /** A run whose newest request nobody decided is on the person's wait, wherever its steps would go next. */
    private static Optional<FactoryRoute.Route> waitingForPerson(RunBoard board) {
        List<HumanRequest> requests = board.humanRequests();
        if (requests.isEmpty() || board.decision(requests.getLast().id()).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(FactoryRoute.Route.to(FactoryRoute.AWAIT_PERSON, requests.getLast().waitingReason()));
    }

    /** What the node a run is on is doing, read from the run's status. */
    private static String nodeState(RunState state) {
        return switch (state.status()) {
            case RUNNING -> ACTIVE;
            case WAITING -> WAITING;
            case COMPLETED -> DONE;
            case FAILED, ESCALATED, TERMINATED -> FAILED;
        };
    }

    /** A node the run has left: done when a step succeeded there, failed when it only ever failed. */
    private static String reached(List<Attempt> attempts) {
        if (attempts.isEmpty()) {
            return PENDING;
        }
        return attempts.stream().anyMatch(attempt -> attempt.result().equals(StepAttempt.Result.SUCCEEDED.name()))
                ? DONE : FAILED;
    }

    /** The rounds of a review's node, oldest first; every other node has none. */
    private List<ReviewRound> rounds(RunBoard board, String node, List<RecordedAttempt> attempts) {
        if (node.equals(AgentId.ARCHITECTURE_DESIGN_REVIEW.value())) {
            return rounds(board, attempts, this.limits.maxDesignReviewRounds(), recorded -> {
                DesignReview review = board.output(recorded, DesignReview.class);
                return new Verdict(review.verdict(), review.approved(), review.last(), FactoryRoute.designSentTo(review),
                        review.findings().stream().map(finding -> new ReviewFinding(finding.target(), finding.ref(),
                                finding.requirementId(), finding.kind(), finding.problem(), finding.change())).toList(),
                        List.of());
            });
        }
        if (node.equals(AgentId.ARCHITECTURE_REVIEW.value())) {
            return rounds(board, attempts, this.limits.maxReviewRounds(), recorded -> {
                ArchitectureReview review = board.output(recorded, ArchitectureReview.class);
                return new Verdict(review.verdict(), review.approved(), review.last(), FactoryRoute.testSentTo(review),
                        review.findings().stream().map(finding -> new ReviewFinding(finding.target(), finding.ref(),
                                finding.requirementId(), finding.kind(), finding.problem(), finding.change())).toList(),
                        List.of());
            });
        }
        if (node.equals(AgentId.ARCHITECTURE_DELIVERY_REVIEW.value())
                || node.equals(AgentId.DEVELOPMENT_VALIDATE.value())) {
            return rounds(board, attempts, this.limits.maxReviewRounds(), recorded -> {
                DeliveryReview review = board.output(recorded, DeliveryReview.class);
                return new Verdict(review.approved() ? "approved" : "revise", review.approved(), false,
                        AgentId.DEVELOPMENT_IMPLEMENT, List.of(), review.findings());
            });
        }
        return List.of();
    }

    /**
     * Each round with an accepted success, including ones after a gap: code can be sent back before
     * delivery reaches its final review. A last round does not send the work back again.
     */
    private static List<ReviewRound> rounds(RunBoard board, List<RecordedAttempt> attempts, int limit,
            Function<RecordedAttempt, Verdict> read) {
        List<ReviewRound> rounds = new ArrayList<>();
        List<StepKey> keys = attempts.stream().filter(recorded -> recorded.attempt().succeeded())
                .map(recorded -> new StepKey(recorded.attempt().step())).distinct()
                .sorted(Comparator.comparingInt(StepKey::round)).toList();
        for (StepKey key : keys) {
            Optional<RecordedAttempt> success = board.succeeded(key);
            if (success.isEmpty()) {
                continue;
            }
            int round = key.round();
            Verdict verdict = read.apply(success.get());
            boolean last = !verdict.approved() && (verdict.last() || round >= limit);
            rounds.add(new ReviewRound(round, verdict.verdict(), last,
                    verdict.approved() || last ? "" : verdict.sentTo().value(), verdict.findings(),
                    verdict.deliveryFindings()));
        }
        return List.copyOf(rounds);
    }

    private static Attempt attempt(RecordedAttempt recorded) {
        StepAttempt made = recorded.attempt();
        return new Attempt(made.step(), made.number(), made.result().name(), made.failureKind(), made.reason(),
                made.detail(), made.promptTokens(), made.completionTokens(), made.modelCalls(), made.repairs(),
                made.costUsd(), made.model(), made.routing());
    }

    private static int done(Workflow workflow) {
        return (int) workflow.nodes().stream()
                .filter(node -> node.state().equals(DONE) && FactoryRoute.STEPS.contains(node.id())).count();
    }

    /** The graph a run walks, the same for every run. */
    public record Shape(List<Node> nodes, List<Edge> edges) {
    }

    /** One node. {@code kind} is {@code step} for work the factory performs and {@code control} for the rest. */
    public record Node(String id, String kind, String title) {
    }

    /** One route between nodes, labelled with what sends a run along it. */
    public record Edge(String from, String to, String label) {
    }

    /** One workflow listed: the node it is on and how many of its steps are done. */
    public record Summary(String work, String clientId, String status, String reason, String active,
            String activeState, int done, int steps) {
    }

    /**
     * One run's workflow: where it is, what it has spent, and the state of every node.
     *
     * @param active the node the run is on
     * @param activeState what that node is doing
     * @param activeReason why the run routed there, such as {@code awaiting-answers}; empty for a step
     */
    public record Workflow(String work, String clientId, String status, String reason, String active,
            String activeState, String activeReason, long startedAtMillis, long updatedAtMillis, long tokensSpent,
            int stepsRun, int checkpoints, List<String> contexts, List<NodeState> nodes) {
    }

    /**
     * One node of one run, with every attempt its agent made, oldest first.
     *
     * @param rounds what each round of a review decided, oldest first; empty on every other node
     */
    public record NodeState(String id, String state, List<Attempt> attempts, List<ReviewRound> rounds) {
    }

    /**
     * One round of a review, read from the round's newest success.
     *
     * @param verdict {@code approved} or {@code revise}
     * @param last whether the round asked for changes when no further round was left
     * @param sentTo the step the round sent the run back to; empty on an approval and on a last round
     */
    public record ReviewRound(int round, String verdict, boolean last, String sentTo, List<ReviewFinding> findings,
            List<DeliveryReview.Finding> deliveryFindings) {

        /** A design or test review round. */
        public ReviewRound(int round, String verdict, boolean last, String sentTo, List<ReviewFinding> findings) {
            this(round, verdict, last, sentTo, findings, List.of());
        }
    }

    /** One finding of a review round, in the shape the design review and the review of the tests share. */
    public record ReviewFinding(String target, String ref, String requirementId, String kind, String problem,
            String change) {
    }

    /** What a review round decided, before the view works out where it sent the run. */
    private record Verdict(String verdict, boolean approved, boolean last, AgentId sentTo,
            List<ReviewFinding> findings, List<DeliveryReview.Finding> deliveryFindings) {
    }

    /** One attempt at a step, as the board recorded it. */
    public record Attempt(String step, int number, String result, String failureKind, String reason, String detail,
            long promptTokens, long completionTokens, int modelCalls, int repairs, double costUsd, String model,
            List<String> routing) {
    }
}
