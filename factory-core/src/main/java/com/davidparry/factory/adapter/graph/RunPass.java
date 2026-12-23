package com.davidparry.factory.adapter.graph;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.AttemptListener;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.RunBudget;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.agent.StepOptions;
import com.davidparry.factory.domain.agent.StepOutcome;
import com.davidparry.factory.domain.design.ApplicationSurvey;
import com.davidparry.factory.domain.design.RequirementsAndDraft;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.ArchitectureSurvey;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.OpenQuestions;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.SessionRepositories;
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.domain.design.ApplicationRead;
import com.davidparry.factory.domain.run.ApplicationLocator;
import com.davidparry.factory.domain.run.ContextRunMemory;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.HumanGate;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.RiskTier;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunGovernance;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.StatusNotice;

/**
 * One pass of a run on the graph, shared by the graph's hooks, interceptors and nodes: the work's
 * board, the contexts and start time the run keeps, the route the board calls for, and where the pass
 * stopped.
 */
final class RunPass {

    private static final String CONSECUTIVE_FAILURES = "consecutive-failures";

    /** The screen's refusals that fail a step and escalate the run; a narrative is not a requirement, so not out-of-scope. */
    static final Set<ReasonCode> SCREENED = EnumSet.of(ReasonCode.PROMPT_INJECTION, ReasonCode.HARMFUL_REQUEST,
            ReasonCode.SCREEN_UNAVAILABLE);

    /** The steps that run before design, which a person's confirmation of the catalog does not hold back. */
    private static final Set<AgentId> BEFORE_DESIGN = Set.of(AgentId.ARCHITECTURE_SURVEY, AgentId.READINESS,
            AgentId.REQUIREMENTS_CATALOG);

    private static final StepKey CATALOG = StepKey.of(AgentId.REQUIREMENTS_CATALOG, 1);

    private final GraphRunDriver.Wiring wiring;

    private final RunBoard board;

    private final boolean firstStart;

    private final boolean awaitedAnswers;

    private final List<ContextId> contexts;

    private final List<ContextId> publishTo;

    private final List<ContextId> targets;

    private final long started;

    private int stepsRun;

    private boolean asking;

    private FactoryRoute.@Nullable Route route;

    private HumanGate.@Nullable Stop held;

    private @Nullable RunResult result;

    RunPass(GraphRunDriver.Wiring wiring, RunBoard board, RunRequest request, Optional<RunState> previous) {
        this.wiring = Objects.requireNonNull(wiring, "wiring");
        this.board = Objects.requireNonNull(board, "board");
        this.firstStart = previous.isEmpty();
        this.awaitedAnswers = previous.filter(RunState::awaitingAnswers).isPresent();
        this.contexts = previous.map(state -> state.contexts().stream().map(ContextId::new).toList())
                .orElse(request.contexts());
        this.publishTo = previous.map(state -> state.publishTo().stream().map(ContextId::new).toList())
                .orElse(request.publishTo());
        this.targets = wiring.publication().targets(this.contexts, this.publishTo);
        this.started = previous.map(RunState::startedAtMillis).orElseGet(wiring.clock()::millis);
    }

    GraphRunDriver.Wiring wiring() {
        return this.wiring;
    }

    RunBoard board() {
        return this.board;
    }

    /** At the first start, writes who owns the run and its risk tier, when the request names either. */
    void recordGovernance(RunRequest request) {
        if (!this.firstStart || (request.owner().isBlank() && request.riskTier() == null)) {
            return;
        }
        RiskTier tier = request.riskTier() == null ? RiskTier.LOW : request.riskTier();
        this.board.record(new RunGovernance(request.owner(), tier));
    }

    /** At the first start, writes the application locator when the request names one. */
    void recordApplication(RunRequest request) {
        if (!this.firstStart || request.application().isBlank()) {
            return;
        }
        this.board.record(ApplicationLocator.parse(request.application()));
    }

    /**
     * At the first start the run draws on its memory contexts and the board is compacted. Every start
     * records the run running.
     */
    void started() {
        if (this.firstStart) {
            this.wiring.runMemory().started(this.board, this.contexts);
            this.wiring.compactor().compact(this.board.work());
        }
        record(RunStatus.RUNNING, null, null);
    }

    /**
     * The requirements, then each answer a person gave, oldest first, then each decision note, then
     * each application survey the technical step recorded, until the screen refuses one. The answers a memory context brought in count as a person's: a person
     * gave them to an earlier run, whose screen may have been weaker. Then each reading of the
     * checkouts' builds and each test run the testing steps recorded, which came from the client's
     * repository; they are not requirements, so only an injection, a harmful request or a screen that
     * cannot judge refuses them.
     */
    Optional<ReasonCode> screen() {
        long began = this.wiring.clock().millis();
        Optional<ReasonCode> blocked = this.wiring.screen().inspect(this.board.requirements().orElse(""));
        for (MemoryEntry answer : this.board.written(MemoryId.PRIOR_QA)) {
            if (blocked.isPresent()) {
                break;
            }
            if (answer.producer().equals(Producer.human()) || ContextRunMemory.isCopy(answer.producer())) {
                blocked = this.wiring.screen().inspect(answer.payload());
            }
        }
        for (String note : this.board.decisionNotes()) {
            if (blocked.isPresent()) {
                break;
            }
            blocked = this.wiring.screen().inspect(note);
        }
        for (MemoryEntry survey : this.board.written(MemoryId.SURVEY)) {
            if (blocked.isPresent()) {
                break;
            }
            blocked = this.wiring.screen().inspect(survey.payload());
        }
        for (MemoryId slice : List.of(MemoryId.PROJECT, MemoryId.TEST_RUNS)) {
            for (MemoryEntry read : this.board.written(slice)) {
                if (blocked.isPresent()) {
                    break;
                }
                blocked = this.wiring.screen().inspect(read.payload()).filter(SCREENED::contains);
            }
        }
        this.wiring.observer().screened(blocked.map(ReasonCode::code).orElse(RunObserver.ALLOWED),
                Duration.ofMillis(Math.max(0, this.wiring.clock().millis() - began)));
        return blocked;
    }

    /**
     * The route the board called for when the run last left a node. The first edge out of every node
     * but a preparing one rereads it, and the walker tries a node's edges in order, so a route is read
     * before any is asked for.
     */
    FactoryRoute.Route route() {
        return this.route;
    }

    /**
     * Reads the board for the route out of the node the run is leaving: to a person, or to escalate,
     * when the {@link HumanGate} holds or ends the run, and where {@link FactoryRoute} sends it
     * otherwise.
     */
    FactoryRoute.Route reroute() {
        this.route = this.wiring.gate().hold(this.board).map(FactoryRoute.Route::held)
                .orElseGet(() -> FactoryRoute.next(this.board, this.wiring.limits(), this.wiring.repositories()));
        return this.route;
    }

    /**
     * The limit the route's step would cross by starting now: the deadline, less the time spent
     * waiting for people, the token budget, or, for a step not tried yet, the step limit.
     */
    Optional<String> limitReached() {
        FactoryRoute.Step<?, ?> step = routedStep();
        RunLimits limits = this.wiring.limits();
        long ran = this.wiring.clock().millis() - this.started - this.wiring.gate().waitedMillis(this.board);
        if (ran >= limits.maxDuration().toMillis()) {
            return Optional.of(ReasonCode.RUN_DEADLINE.code());
        }
        if (this.board.tokensSpent() >= limits.maxTokens()) {
            return Optional.of(ReasonCode.TOKEN_BUDGET.code());
        }
        if (this.board.attempts(step.key()).isEmpty() && this.board.stepsStarted() >= limits.maxSteps()) {
            return Optional.of(ReasonCode.STEP_LIMIT.code());
        }
        return Optional.empty();
    }

    FactoryRoute.Step<?, ?> routedStep() {
        return Objects.requireNonNull(route().step(), "the route runs no step");
    }

    /**
     * Runs the route's step through the step runner. A step that does not succeed ends the run, or
     * asks a person when its pack says so, and the pass keeps that request for the run to wait at.
     * The request's reason is what the step's last failure said, such as the guard's refusal, so the
     * person reads why it stopped. A design step does not run while the run waits for a person to
     * confirm the catalog.
     */
    String step(String work) {
        FactoryRoute.Step<?, ?> step = routedStep();
        if (!BEFORE_DESIGN.contains(step.agent()) && !catalogConfirmed()) {
            return work;
        }
        this.stepsRun++;
        HumanGate gate = this.wiring.gate();
        switch (runStep(step)) {
            case StepOutcome.Succeeded<?> succeeded -> {
            }
            case StepOutcome.Failed<?> failed -> {
                if (failed.failure().is(ReasonCode.TRACEABILITY)) {
                    this.wiring.observer().guardrailViolated(ReasonCode.TRACEABILITY);
                }
                Optional<ReasonCode> screened = ReasonCode.of(failed.failure().reason()).filter(SCREENED::contains);
                if (screened.isPresent()) {
                    this.wiring.observer().guardrailViolated(step.agent(), AppMeters.NONE, screened.get());
                    throw new RunStop(stopped(RunStatus.ESCALATED, screened.get().code(), step.key().value()));
                }
                if (failed.failure().is(ReasonCode.SANDBOX_UNAVAILABLE)) {
                    this.wiring.observer().guardrailViolated(step.agent(), AppMeters.NONE, ReasonCode.SANDBOX_UNAVAILABLE);
                }
                String asked = said(failed.failure(), failed.failure().reason());
                keep(gate.failed(this.board, step.agent(), step.key(), asked)
                        .orElseGet(() -> stopped(RunStatus.FAILED, failed.failure().reason(), step.key().value())));
            }
            case StepOutcome.Escalated<?> escalated -> keep(
                    gate.failed(this.board, step.agent(), step.key(), said(escalated.failure(), CONSECUTIVE_FAILURES))
                            .orElseGet(() -> stopped(RunStatus.ESCALATED, CONSECUTIVE_FAILURES, step.key().value())));
            case StepOutcome.Terminated<?> terminated -> throw new RunStop(
                    stopped(RunStatus.TERMINATED, terminated.failure().reason(), step.key().value()));
            case StepOutcome.Paused<?> paused -> keep(gate.paused(this.board, step.agent(), step.key(), paused.rule(),
                    said(paused.failure(), paused.failure().reason())));
        }
        return work;
    }

    /**
     * The reason a person reads for a step that stopped: what its last failure said, or {@code code}
     * when it said nothing.
     */
    private static String said(StepFailure failure, String code) {
        return failure.detail().isBlank() ? code : failure.detail();
    }

    /**
     * Design starts only from requirements a person confirmed. While an ask the catalog step wrote is
     * not confirmed and ready in its spec catalog, the run waits at the catalog pack's
     * {@code confirm} rule, whose page shows each ask and the requirements under it. Once a person
     * approves, the spec server records the confirmation as theirs; an ask it still finds not ready
     * asks again, with the server's reasons. An approval is of what its page showed: once a step has
     * run after it, an ask a later step left not confirmed or not ready, such as one the technical
     * design wrote a requirement under that the server held back, asks the person again. False while
     * the run waits.
     */
    private boolean catalogConfirmed() {
        SessionRepositories repositories = this.wiring.repositories();
        Optional<String> unconfirmed = repositories.unconfirmed(this.board.view());
        if (unconfirmed.isEmpty()) {
            return true;
        }
        long attempt = this.board.succeeded(CATALOG).map(recorded -> recorded.entry().sequence()).orElse(0L);
        HumanGate gate = this.wiring.gate();
        String reason = unconfirmed.get();
        if (gate.approved(this.board, attempt)) {
            Optional<String> waiting = repositories.confirm(this.board.view());
            if (waiting.isEmpty()) {
                return true;
            }
            reason = waiting.get() + "\n\n" + repositories.unconfirmed(this.board.view()).orElse("");
        }
        keep(gate.confirm(this.board, AgentId.REQUIREMENTS_CATALOG, CATALOG, reason, attempt));
        return false;
    }

    /** Prepares the wait for answers to the newest verdict's questions. */
    String askAnswers(String work) {
        waitForAnswers();
        return work;
    }

    /**
     * What the run tells its caller as it waits for answers. A pass that resumed at the wait without
     * an answer takes the clarification round up where an earlier pass left it.
     */
    Waiting waitingForAnswers(String work) {
        if (this.held == null) {
            waitForAnswers();
        }
        return waiting();
    }

    /**
     * The run waits for answers. That starts a clarification round, whose notice asks the verdict's
     * questions, unless the run already waited for them when this pass took it up and the pass ran no
     * step, so nothing new asked.
     */
    private void waitForAnswers() {
        this.asking = this.stepsRun > 0 || !this.awaitedAnswers;
        if (this.asking) {
            this.wiring.observer().clarificationRound();
        }
        this.held = stopped(RunStatus.WAITING, RunState.AWAITING_ANSWERS, null);
    }

    /**
     * Prepares the wait for a person: at the request this pass opened, else at the open request an
     * earlier pass opened, else at the review the newest success is owed, which it opens.
     */
    String askPerson(String work) {
        if (this.held == null) {
            HumanGate.Stop routed = Objects.requireNonNull(route().stop(), "the gate routes to a person");
            keep(routed.request() != null ? routed : this.wiring.gate().review(this.board));
        }
        return work;
    }

    /**
     * What the run tells its caller as it waits for a person. A pass that resumed at the wait without a
     * decision holds the newest request, which an earlier pass opened.
     */
    Waiting waitingForPerson(String work) {
        if (this.held == null) {
            this.held = this.wiring.gate().waitingAt(this.board.humanRequests().getLast());
        }
        return waiting();
    }

    /** The interruption names the reason and the step of the wait, never a request's link. */
    private Waiting waiting() {
        return new Waiting(this.held.reason(), this.held.step());
    }

    /**
     * What a person did about the wait the run's checkpoint is at, read from the board: at
     * {@code ask-answers}, an answer newer than the newest verdict; at {@code ask-person}, a decision on
     * the newest request, or that request's expiry. Empty while they have done neither, so the run
     * waits there again.
     */
    Optional<HumanReply> reply(String node) {
        if (node.equals(FactoryGraph.ASK_ANSWERS)) {
            long answer = this.board.newestSequence(MemoryId.PRIOR_QA);
            return answer > FactoryRoute.verdicts(this.board).getLast().entry().sequence()
                    ? Optional.of(HumanReply.answered(answer)) : Optional.empty();
        }
        HumanRequest newest = this.board.humanRequests().getLast();
        Optional<HumanDecision> decision = this.board.decision(newest.id());
        if (decision.isPresent()) {
            return Optional.of(HumanReply.decided(newest.id(), decision.get().outcome(),
                    this.board.newestSequence(MemoryId.HUMAN_DECISIONS)));
        }
        return this.wiring.gate().expired(newest) ? Optional.of(HumanReply.expired(newest.id())) : Optional.empty();
    }

    /**
     * Readiness ran out of clarification rounds: its pack's {@code failed} rule asks a person, whom the
     * run then waits for, or the run escalates. A run whose last review still asks for changes, with
     * no person's approval, escalates.
     */
    String roundsExhausted(String work) {
        keep(this.wiring.gate().roundsExhausted(this.board)
                .orElseGet(() -> stopped(RunStatus.ESCALATED, route().reason(), null)));
        return work;
    }

    /** Ends the run escalated for the route's reason, or at the stop a person's request ended it with. */
    String escalate(String work) {
        FactoryRoute.Route escalated = route();
        throw new RunStop(escalated.stop() != null ? escalated.stop()
                : stopped(RunStatus.ESCALATED, escalated.reason(), null));
    }

    /**
     * Commits verified delivery to the catalog and adds the run to its memory contexts. The journals
     * remain until the final state is recorded, so a resumed pass can repeat a partial catalog mark.
     */
    String complete(String work) {
        if (DeliveryRoute.VERIFIED.equals(route().reason())) {
            try {
                new DeliverySteps(this.wiring, this.board, this.contexts).deliver();
            }
            catch (RuntimeException failure) {
                throw new RunStop(stopped(RunStatus.FAILED, ReasonCode.SPEC_REFUSED.code(),
                        AgentId.ARCHITECTURE_DELIVERY_REVIEW.value()));
            }
        }
        this.wiring.runMemory().completed(this.board, this.targets);
        return work;
    }

    /**
     * Keeps a wait for the run to be interrupted at, and recorded waiting at once it is; any other stop
     * ends the run with a {@link RunStop}.
     */
    private void keep(HumanGate.Stop stop) {
        if (stop.status() != RunStatus.WAITING) {
            throw new RunStop(stop);
        }
        this.held = stop;
    }

    /** Whether the pass keeps a wait, so the step it just left asked a person rather than succeeding. */
    boolean holding() {
        return this.held != null;
    }

    HumanGate.Stop held() {
        return Objects.requireNonNull(this.held, "the pass holds no stop");
    }

    /**
     * Records where the pass stopped, with the memory job a final status calls for, archives a
     * completed run, and publishes the status notice, with the questions of a clarification round
     * this pass started. A request this pass opened is sent to its inboxes only after the run is
     * recorded waiting at it.
     */
    void finish(HumanGate.Stop stop) {
        RunStatus status = stop.status();
        if (status.isFinal() && status != RunStatus.COMPLETED && (DeliverySteps.STEPS.stream()
                .anyMatch(id -> stop.step() != null && stop.step().startsWith(id.value()))
                || this.board.attempts().stream().anyMatch(attempt -> AgentId.DEVELOPMENT_IMPLEMENT.value()
                        .equals(attempt.attempt().agent())))) {
            new DeliverySteps(this.wiring, this.board, this.contexts).rollbackCandidates();
        }
        String reason = stop.reason().isEmpty() ? null : stop.reason();
        RunState state = status.isFinal() ? recordEnd(status, reason, stop.step()) : record(status, reason, stop.step());
        if (status == RunStatus.COMPLETED) {
            this.wiring.repositories().endTests(this.board.view());
            this.wiring.archive().store(this.board.work(), this.board.snapshot());
        }
        if (status == RunStatus.WAITING || status == RunStatus.COMPLETED || status == RunStatus.ESCALATED) {
            this.wiring.notice().publish(new StatusNotice(this.board.work(), status, reason,
                    this.wiring.gate().statusRequest(stop), this.asking ? questions() : List.of()));
        }
        if (stop.opened()) {
            this.wiring.observer().humanRequested(new AgentId(stop.request().agent()), stop.request().kind(),
                    stop.request().rule());
            this.wiring.gate().notifyOpened(this.board.work(), stop);
        }
        this.result = new RunResult(state, this.stepsRun);
    }

    RunResult result() {
        return Objects.requireNonNull(this.result, "the pass has not stopped");
    }

    private List<String> questions() {
        List<ReadinessVerdict> rounds = FactoryRoute.verdicts(this.board).stream()
                .map(verdict -> this.board.output(verdict, ReadinessVerdict.class))
                .toList();
        return OpenQuestions.of(rounds, this.wiring.limits().maxQuestions());
    }

    static HumanGate.Stop stopped(RunStatus status, @Nullable String reason, @Nullable String step) {
        return new HumanGate.Stop(status, reason == null ? "" : reason, step, null, null);
    }

    /**
     * A catalog pass whose checkout was refused or whose spec file no longer matches the recorded
     * one. The next readiness round is the clarification, the catalog model is not called, and the
     * catalog step is not recorded as succeeded, so the route waits instead of designing.
     */
    private boolean checkoutRefused(AgentId id) {
        if (!AgentId.REQUIREMENTS_CATALOG.equals(id)) {
            return false;
        }
        Optional<String> blocked = this.wiring.repositories().prepare(this.board.view());
        if (blocked.isEmpty()) {
            return false;
        }
        int round = FactoryRoute.verdicts(this.board).size() + 1;
        ReadinessVerdict verdict = new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 1, List.of(blocked.get()),
                List.of(), blocked.get());
        this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.READINESS, round)), AgentId.READINESS,
                verdict);
        this.board.recordDecision(AgentId.READINESS, verdict);
        return true;
    }

    private <I, O> StepOutcome<O> runStep(FactoryRoute.Step<I, O> step) {
        AgentId id = step.agent();
        RunObserver observer = this.wiring.observer();
        AttemptListener listener = new AttemptListener() {
            @Override
            public void succeeded(AttemptContext attempt) {
                observer.stepAttempted(id, "succeeded");
            }

            @Override
            public void failed(AttemptContext attempt, StepFailure failure) {
                RunPass.this.board.recordFailure(attempt, id, failure);
                observer.stepAttempted(id, failure.kind());
            }
        };
        StepOptions options = this.wiring.gate().options(this.board, id, step.key());
        I input = step.input();
        if (AgentId.DESIGN_TECHNICAL.equals(id)) {
            TechnicalRead read = readApplication();
            if (read.refused() != null) {
                throw new RunStop(stopped(RunStatus.ESCALATED, read.refused().code(), step.key().value()));
            }
            if (read.waiting() != null) {
                String reason = read.waiting();
                return observer.observeStep(id, () -> this.wiring.runner().run(step.key(), this.board.history(step.key()),
                        attempt -> {
                            throw new StepFailureException(new StepFailure.Fatal(ReasonCode.SCHEMA_INVALID, reason));
                        }, listener, options));
            }
            RequirementsAndDraft drafted = (RequirementsAndDraft) input;
            StringBuilder message = new StringBuilder(drafted.requirements());
            message.append("\n\n").append(read.surveyText());
            for (String note : this.board.decisionNotes()) {
                message.append("\nPerson's note:\n").append(note);
            }
            @SuppressWarnings("unchecked")
            I draftedInput = (I) new RequirementsAndDraft(message.toString(), drafted.draft(), drafted.notes());
            input = draftedInput;
        }
        I shown = input;
        if (AgentId.ARCHITECTURE_SURVEY.equals(id)) {
            @SuppressWarnings("unchecked")
            StepOutcome<O> surveyed = (StepOutcome<O>) observer.observeStep(id, () -> this.wiring.runner()
                    .run(step.key(), this.board.history(step.key()), this::survey, listener, options));
            return surveyed;
        }
        if (AgentId.ARCHITECTURE_DESIGN_REVIEW.equals(id)) {
            DesignReviewStep review = new DesignReviewStep(this.wiring, this.board, this.contexts);
            @SuppressWarnings("unchecked")
            StepOutcome<O> reviewed = (StepOutcome<O>) observer.observeStep(id, () -> this.wiring.runner()
                    .run(step.key(), this.board.history(step.key()), attempt -> review.attempt(step, attempt), listener,
                            options));
            return reviewed;
        }
        if (TestingSteps.STEPS.contains(id)) {
            TestingSteps testing = new TestingSteps(this.wiring, this.board, this.contexts);
            @SuppressWarnings("unchecked")
            StepOutcome<O> tested = (StepOutcome<O>) observer.observeStep(id, () -> this.wiring.runner()
                    .run(step.key(), this.board.history(step.key()), attempt -> testing.attempt(step, attempt), listener,
                            options));
            return tested;
        }
        if (DeliverySteps.STEPS.contains(id)) {
            DeliverySteps delivery = new DeliverySteps(this.wiring, this.board, this.contexts);
            @SuppressWarnings("unchecked")
            StepOutcome<O> delivered = (StepOutcome<O>) observer.observeStep(id, () -> this.wiring.runner()
                    .run(step.key(), this.board.history(step.key()), attempt -> delivery.attempt(step, attempt), listener,
                            options));
            return delivered;
        }
        Agent<I, O> agent = this.wiring.catalog().require(id, step.inputType(), step.outputType());
        return observer.observeStep(id, () -> this.wiring.runner().run(step.key(), this.board.history(step.key()),
                attempt -> {
                    RunBudget budget = RunBudget.of(this.wiring.limits().maxTokens()).spend(this.board.tokensSpent());
                    if (checkoutRefused(id)) {
                        @SuppressWarnings("unchecked")
                        O skipped = (O) new CatalogDraft(List.of());
                        return skipped;
                    }
                    if (AgentId.DESIGN_TECHNICAL.equals(id)) {
                        this.wiring.repositories().beginDesign(this.board.view());
                    }
                    O value = agent.run(shown, new AgentSession(this.board.work(), budget, attempt,
                            this.contexts));
                    if (value != null) {
                        List<String> asks = write(value);
                        if (this.board.succeeded(step.key()).isEmpty()) {
                            this.board.recordSuccess(attempt, id, value);
                        }
                        if (value instanceof CatalogDraft draft) {
                            acceptCatalog(draft, asks);
                        }
                        if (value instanceof TechnicalDesign design) {
                            this.board.recordTechnicalDesign(design.design());
                        }
                    }
                    return value;
                }, listener, options));
    }

    /**
     * Opens the repository and records the picture already stored when its source fingerprint still
     * matches. The model runs only when the fingerprint changed, or there is no picture yet. No
     * repository records an empty picture. A checkout the git server refuses is a clarification,
     * and this step is not recorded, so the next pass asks and then tries again.
     */
    private ArchitectureBrief survey(AttemptContext attempt) {
        Optional<String> blocked = this.wiring.repositories().open(this.board.view());
        if (blocked.isPresent()) {
            int round = FactoryRoute.verdicts(this.board).size() + 1;
            ReadinessVerdict verdict = new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 1,
                    List.of(blocked.get()), List.of(), blocked.get());
            this.board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.READINESS, round)), AgentId.READINESS,
                    verdict);
            this.board.recordDecision(AgentId.READINESS, verdict);
            return new ArchitectureBrief("");
        }
        Optional<ArchitectureBrief> reused = this.wiring.repositories().surveyed(this.board.view());
        if (reused.isPresent()) {
            screenNarrative(reused.get().narrative());
            this.board.recordSuccess(attempt, AgentId.ARCHITECTURE_SURVEY, reused.get());
            return reused.get();
        }
        Optional<String> input = this.wiring.repositories().surveyInput(this.board.view());
        if (input.isEmpty()) {
            ArchitectureBrief none = new ArchitectureBrief("");
            this.board.recordSuccess(attempt, AgentId.ARCHITECTURE_SURVEY, none);
            return none;
        }
        RunBudget budget = RunBudget.of(this.wiring.limits().maxTokens()).spend(this.board.tokensSpent());
        Agent<ArchitectureSurvey, ArchitectureBrief> agent = this.wiring.catalog()
                .require(AgentId.ARCHITECTURE_SURVEY, ArchitectureSurvey.class, ArchitectureBrief.class);
        ArchitectureBrief written = agent.run(new ArchitectureSurvey(input.get()),
                new AgentSession(this.board.work(), budget, attempt, this.contexts));
        String narrative = written == null ? "" : written.narrative();
        screenNarrative(narrative);
        ArchitectureBrief stored = this.wiring.repositories().acceptSurvey(this.board.view(), narrative);
        this.board.recordSuccess(attempt, AgentId.ARCHITECTURE_SURVEY, stored);
        return stored;
    }

    /**
     * The survey's narrative goes ahead of the requirements in every later prompt, and the model
     * wrote it from the repository's own files, so the screen reads it before it is kept. It is not
     * a requirement, so falling outside the readiness scope does not stop it. An injection, a
     * harmful request or a screen that cannot judge fails the step, and {@link #step} escalates the
     * run as the screen at the start of a pass does.
     */
    private void screenNarrative(String narrative) {
        Optional<ReasonCode> refused = this.wiring.screen().inspect(narrative).filter(SCREENED::contains);
        if (refused.isPresent()) {
            throw new StepFailureException(new StepFailure.Fatal(refused.get(),
                    "the screen refused the architecture survey's narrative"));
        }
    }

    /**
     * Writes a catalog or technical reply into the checkouts' spec catalogs, and the technical design
     * into their design directories, ending with what the design review rounds found, before the
     * attempt is recorded as succeeded, so a write the spec server refuses fails the attempt. The asks
     * the catalog step wrote; none for any other reply.
     */
    private List<String> write(Object value) {
        if (value instanceof CatalogDraft draft) {
            return this.wiring.repositories().write(this.board.view(), draft);
        }
        if (value instanceof TechnicalDesign design) {
            List<SessionRepositories.TechnicalRequirement> requirements = new ArrayList<>();
            for (TechnicalDesign.Requirement requirement : design.requirements()) {
                requirements.add(new SessionRepositories.TechnicalRequirement(requirement.title(), requirement.story(),
                        requirement.given(), requirement.when(), requirement.then()));
            }
            this.wiring.repositories().acceptDesign(this.board.view(), design.design(), requirements);
            List<String> found = FactoryRoute.designFindings(this.board).stream().map(FactoryRoute.DesignFinding::line)
                    .toList();
            if (!found.isEmpty()) {
                this.wiring.repositories().recordReview(this.board.view(), found);
            }
        }
        return List.of();
    }

    /**
     * Reads the application the run points at. A run that named none is the session directory,
     * {@code sandbox/<session id>}, the same folder its checkouts use. A private remote, or a tree
     * with no recognized build file, waits when the pack asks on failure, and does not call the
     * model. Survey text the input screen refuses escalates the run before the model sees it.
     */
    private TechnicalRead readApplication() {
        ApplicationLocator locator = this.board.application().orElseGet(this::locatorFromNotes);
        if (locator.missing()) {
            locator = sessionDirectory();
        }
        boolean asks = this.wiring.gate().asksOnFailure(AgentId.DESIGN_TECHNICAL);
        if (locator.missing() || locator.restricted()) {
            return asks ? TechnicalRead.waiting(locator.missing() ? "No application was named"
                    : "A private repository is not cloned") : TechnicalRead.absent();
        }
        ApplicationRead read = this.wiring.applications().read(locator.value());
        if (!read.ready()) {
            return asks ? TechnicalRead.waiting(read.waiting()) : TechnicalRead.absent();
        }
        this.board.recordSurvey(read.survey());
        Optional<ReasonCode> refused = this.wiring.screen().inspect(read.survey().text());
        if (refused.isPresent()) {
            return TechnicalRead.refused(refused.get());
        }
        return TechnicalRead.ready(read.survey().text());
    }

    /** A needs-info note that names a directory or a public URL, when the start named none. */
    private ApplicationLocator locatorFromNotes() {
        for (String note : this.board.decisionNotes()) {
            ApplicationLocator parsed = ApplicationLocator.parse(note);
            if (parsed.publicRemote() || parsed.restricted()) {
                this.board.record(parsed);
                return parsed;
            }
            for (String token : note.split("\\s+")) {
                try {
                    if (java.nio.file.Files.isDirectory(java.nio.file.Path.of(token))) {
                        ApplicationLocator directory = new ApplicationLocator(token);
                        this.board.record(directory);
                        return directory;
                    }
                }
                catch (java.nio.file.InvalidPathException ignored) {
                    // A note that is not a path stays a note.
                }
            }
        }
        return ApplicationLocator.none();
    }

    /**
     * {@code sandbox/<session id>}. The session id has to be one path segment, so the directory
     * stays inside the sandbox. No sandbox, or an id that is not one segment, names nothing.
     */
    private ApplicationLocator sessionDirectory() {
        java.nio.file.Path sandbox = this.wiring.sandbox();
        if (sandbox == null) {
            return ApplicationLocator.none();
        }
        String segment = this.board.work().value();
        if (segment.equals(".") || segment.equals("..") || !segment.matches("[A-Za-z0-9._-]+")) {
            return ApplicationLocator.none();
        }
        java.nio.file.Path directory = sandbox.toAbsolutePath().normalize().resolve(segment).normalize();
        return new ApplicationLocator(directory.toString());
    }

    /** What the technical step found before it calls the model. */
    private record TechnicalRead(@Nullable String surveyText, @Nullable String waiting, @Nullable ReasonCode refused) {

        static TechnicalRead ready(String surveyText) {
            return new TechnicalRead(surveyText, null, null);
        }

        static TechnicalRead waiting(String reason) {
            return new TechnicalRead(null, reason, null);
        }

        static TechnicalRead absent() {
            return new TechnicalRead("No application was located.", null, null);
        }

        static TechnicalRead refused(ReasonCode reason) {
            return new TechnicalRead(null, null, reason);
        }
    }

    /**
     * Records the asks the catalog step wrote, in place of those of an earlier pass, and the name and
     * version of the spec server that wrote them, then posts its criteria and records the catalog.
     */
    private void acceptCatalog(CatalogDraft draft, List<String> asks) {
        if (!asks.isEmpty() || this.board.view().latest(MemoryId.ASKS, String.class).isPresent()) {
            this.board.recordAsks(asks);
        }
        String release = this.wiring.repositories().release();
        if (!asks.isEmpty() && !release.isBlank()) {
            this.board.recordSpecRelease(release);
        }
        List<String> lines = new ArrayList<>(this.wiring.repositories().criteria(this.board.view()));
        if (lines.isEmpty()) {
            lines.addAll(draft.lines());
        }
        String latest = this.board.requirements().orElse("");
        StringBuilder added = new StringBuilder();
        for (String line : lines) {
            String posted = line.strip();
            if (!posted.isEmpty() && !latest.contains(posted)) {
                added.append(posted).append('\n');
            }
        }
        if (!added.isEmpty()) {
            this.board.appendAtHead(Producer.agent(AgentId.REQUIREMENTS_CATALOG.value()),
                    List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", latest + "\n" + added)));
        }
        this.wiring.requirements().accepted(this.board.view(), this.targets);
        this.wiring.repositories().remember(this.board.view());
    }

    private RunState record(RunStatus status, @Nullable String reason, @Nullable String step) {
        RunState state = state(status, reason, step);
        this.board.record(state);
        this.wiring.observer().runStatusChanged(status);
        return state;
    }

    /** Records a final status through the wiring's memory jobs, which write the job its end calls for with it. */
    private RunState recordEnd(RunStatus status, @Nullable String reason, @Nullable String step) {
        RunState state = state(status, reason, step);
        this.wiring.jobs().recordEnd(this.board, state, this.targets);
        this.wiring.observer().runStatusChanged(status);
        return state;
    }

    private RunState state(RunStatus status, @Nullable String reason, @Nullable String step) {
        long now = Math.max(this.started, this.wiring.clock().millis());
        return new RunState(status, reason, step, this.contexts.stream().map(ContextId::value).toList(), this.started,
                now, this.board.tokensSpent(), this.board.stepsStarted(),
                this.publishTo.stream().map(ContextId::value).toList());
    }

    /** What a run waiting at a node tells its caller: why it waits, and at which step. */
    record Waiting(String reason, @Nullable String step) {
    }
}
