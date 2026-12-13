package com.davidparry.factory.adapter.graph;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.InteractionRequiredException;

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
import com.davidparry.factory.domain.readiness.SpecDocument;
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
import com.davidparry.factory.observability.AppMeters;
import com.davidparry.factory.domain.design.ApplicationRead;
import com.davidparry.factory.domain.run.ApplicationLocator;
import com.davidparry.factory.domain.run.ContextRunMemory;
import com.davidparry.factory.domain.run.HumanGate;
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

    private final GraphRunDriver.Wiring wiring;

    private final RunBoard board;

    private final boolean firstStart;

    private final boolean awaitedAnswers;

    private final List<ContextId> contexts;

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
     * The requirements, then each answer a person gave, oldest first, then each decision note, until
     * the screen refuses one. The answers a memory context brought in count as a person's: a person
     * gave them to an earlier run, whose screen may have been weaker.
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
        this.wiring.observer().screened(blocked.map(ReasonCode::code).orElse(RunObserver.ALLOWED),
                Duration.ofMillis(Math.max(0, this.wiring.clock().millis() - began)));
        return blocked;
    }

    /**
     * The route the board called for when the run last left a node. The first edge out of every node
     * rereads it, and the walker tries a node's edges in order, so a route is read before any is asked for.
     */
    FactoryRoute.Route route() {
        return this.route;
    }

    /** Reads the board for the route out of the node the run is leaving. */
    FactoryRoute.Route reroute() {
        this.route = FactoryRoute.next(this.board, this.wiring.limits(), this.wiring.repositories());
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
     * asks a person when its pack says so.
     */
    String step(String work, ExecutionContext context) {
        FactoryRoute.Step<?, ?> step = routedStep();
        String node = route().node();
        this.stepsRun++;
        HumanGate gate = this.wiring.gate();
        return switch (runStep(step)) {
            case StepOutcome.Succeeded<?> succeeded -> work;
            case StepOutcome.Failed<?> failed -> {
                if (failed.failure().is(ReasonCode.TRACEABILITY)) {
                    this.wiring.observer().guardrailViolated(ReasonCode.TRACEABILITY);
                }
                String asked = failed.failure().reason();
                if (failed.failure().is(ReasonCode.SANDBOX_UNAVAILABLE)) {
                    this.wiring.observer().guardrailViolated(step.agent(), AppMeters.NONE, ReasonCode.SANDBOX_UNAVAILABLE);
                    if (!failed.failure().detail().isBlank()) {
                        asked = failed.failure().detail();
                    }
                }
                throw stop(gate.failed(this.board, step.agent(), step.key(), asked)
                        .orElseGet(() -> stopped(RunStatus.FAILED, failed.failure().reason(), step.key().value())),
                        node, context);
            }
            case StepOutcome.Escalated<?> escalated -> throw stop(
                    gate.failed(this.board, step.agent(), step.key(), CONSECUTIVE_FAILURES)
                            .orElseGet(() -> stopped(RunStatus.ESCALATED, CONSECUTIVE_FAILURES, step.key().value())),
                    node, context);
            case StepOutcome.Terminated<?> terminated -> throw stop(
                    stopped(RunStatus.TERMINATED, terminated.failure().reason(), step.key().value()), node, context);
            case StepOutcome.Paused<?> paused -> throw stop(
                    gate.paused(this.board, step.agent(), step.key(), paused.rule(), paused.failure().reason()), node,
                    context);
        };
    }

    /**
     * The run waits for answers. That starts a clarification round, whose notice asks the verdict's
     * questions, unless the run already waited for them when this pass took it up and the pass ran no
     * step, so nothing new asked.
     */
    String awaitAnswers(String work, ExecutionContext context) {
        this.asking = this.stepsRun > 0 || !this.awaitedAnswers;
        if (this.asking) {
            this.wiring.observer().clarificationRound();
        }
        throw stop(stopped(RunStatus.WAITING, route().reason(), null), FactoryRoute.AWAIT_ANSWERS, context);
    }

    /**
     * Readiness ran out of clarification rounds: its pack's {@code failed} rule asks a person, or the
     * run escalates.
     */
    String roundsExhausted(String work, ExecutionContext context) {
        throw stop(this.wiring.gate().roundsExhausted(this.board)
                .orElseGet(() -> stopped(RunStatus.ESCALATED, route().reason(), null)), FactoryRoute.ROUNDS_EXHAUSTED,
                context);
    }

    String escalate(String work, ExecutionContext context) {
        throw stop(stopped(RunStatus.ESCALATED, route().reason(), null), FactoryRoute.ESCALATE, context);
    }

    /** Adds the run to its memory contexts. The run is recorded completed once the graph ends. */
    String complete(String work, ExecutionContext context) {
        this.wiring.runMemory().completed(this.board, this.contexts);
        return work;
    }

    /**
     * Where the pass stops at {@code node}. A wait interrupts the run, and the pass holds the stop
     * until the run is recorded waiting at it; the interruption names the reason and the step, never
     * the request's link. Any other status fails the run with a {@link RunStop}.
     */
    RuntimeException stop(HumanGate.Stop stop, String node, ExecutionContext context) {
        if (stop.status() != RunStatus.WAITING) {
            return new RunStop(stop);
        }
        this.held = stop;
        return new InteractionRequiredException(new Waiting(stop.reason(), stop.step()), context.getRunId(),
                context.getPath() + node);
    }

    HumanGate.Stop held() {
        return Objects.requireNonNull(this.held, "the pass holds no stop");
    }

    /**
     * Records where the pass stopped, archives a completed run, and publishes the status notice, with
     * the questions of a clarification round this pass started. A request this pass opened is sent to
     * its inboxes only after the run is recorded waiting at it.
     */
    void finish(HumanGate.Stop stop) {
        RunStatus status = stop.status();
        String reason = stop.reason().isEmpty() ? null : stop.reason();
        RunState state = record(status, reason, stop.step());
        if (status == RunStatus.COMPLETED) {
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
            I draftedInput = (I) new RequirementsAndDraft(message.toString(), drafted.draft());
            input = draftedInput;
        }
        I shown = input;
        if (AgentId.ARCHITECTURE_SURVEY.equals(id)) {
            @SuppressWarnings("unchecked")
            StepOutcome<O> surveyed = (StepOutcome<O>) observer.observeStep(id, () -> this.wiring.runner()
                    .run(step.key(), this.board.history(step.key()), this::survey, listener, options));
            return surveyed;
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
                    O value = agent.run(shown, new AgentSession(this.board.work(), budget, attempt,
                            this.contexts));
                    if (value != null) {
                        if (this.board.succeeded(step.key()).isEmpty()) {
                            this.board.recordSuccess(attempt, id, value);
                        }
                        if (value instanceof CatalogDraft draft) {
                            acceptCatalog(draft);
                        }
                        if (value instanceof TechnicalDesign design) {
                            acceptDesign(design);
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
        ArchitectureBrief stored = this.wiring.repositories().acceptSurvey(this.board.view(),
                written == null ? "" : written.narrative());
        this.board.recordSuccess(attempt, AgentId.ARCHITECTURE_SURVEY, stored);
        return stored;
    }

    /** Writes the technical requirements into the catalog and the design into the design directory. */
    private void acceptDesign(TechnicalDesign design) {
        List<SpecDocument.Addition> additions = new ArrayList<>();
        for (TechnicalDesign.Requirement requirement : design.requirements()) {
            additions.add(new SpecDocument.Addition(requirement.title(), requirement.story(), requirement.given(),
                    requirement.when(), requirement.then()));
        }
        this.wiring.repositories().acceptDesign(this.board.view(), design.design(), additions);
        this.board.recordTechnicalDesign(design.design());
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

    /** Saves the catalog reply into the checkout, then posts its criteria and records the catalog. */
    private void acceptCatalog(CatalogDraft draft) {
        this.wiring.repositories().capture(this.board.view(), draft);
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
        this.wiring.requirements().accepted(this.board.view(), this.contexts);
        this.wiring.repositories().remember(this.board.view());
    }

    private RunState record(RunStatus status, @Nullable String reason, @Nullable String step) {
        long now = Math.max(this.started, this.wiring.clock().millis());
        RunState state = new RunState(status, reason, step, this.contexts.stream().map(ContextId::value).toList(),
                this.started, now, this.board.tokensSpent(), this.board.stepsStarted());
        this.board.record(state);
        this.wiring.observer().runStatusChanged(status);
        return state;
    }

    /** What a run waiting at a node tells its caller: why it waits, and at which step. */
    record Waiting(String reason, @Nullable String step) {
    }
}
