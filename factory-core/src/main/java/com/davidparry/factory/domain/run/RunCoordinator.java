package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.AttemptListener;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.RunBudget;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepOptions;
import com.davidparry.factory.domain.agent.StepOutcome;
import com.davidparry.factory.domain.agent.StepRunner;
import com.davidparry.factory.domain.memory.Compactor;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.Producer;

/**
 * Drives a work's run: asks the {@link RunPolicy} for the next step after every step, runs each
 * through the {@link StepRunner} within the run's {@link RunLimits}, and keeps the run's status on
 * the board. Calling it again resumes: completed steps are not run again and a step that was
 * failing keeps its attempt counts. Before the policy is asked, each pass has the
 * {@link PromptScreen} check the requirements and every answer and decision a person gave, on this
 * board or in a memory context the run drew on; a refusal escalates the run before any step. A run
 * escalated for a screen reason is driven again once those texts are allowed. Any other final
 * status is returned as stored.
 *
 * <p>The {@link HumanGate} is asked before every step, and wherever a step would end the run, failed
 * or escalated after failures in a row, or readiness runs out of clarification rounds. When a rule
 * in the agent's pack asks a person, the run waits at the request. Time spent waiting for a
 * decision does not count towards the run's deadline. Budgets, the deadline, the kill switch and
 * screen refusals never ask.
 *
 * <p>The run's {@link RunMemory} is drawn on at its first start and added to when it completes. The
 * board is compacted at the first start and after each step that succeeds. A completed run is
 * archived, and a run that waits, completes or escalates publishes a {@link StatusNotice}. When
 * the {@link KillSwitch} is engaged, the pass is recorded terminated and no model call starts. A
 * call already inside a model finishes, and the next step does not start. The owner and risk tier
 * on the request are written once, at the first start.
 */
public final class RunCoordinator implements RunDriver {

    private static final String CLARIFICATION_ROUNDS = "clarification-rounds";

    private static final String CONSECUTIVE_FAILURES = "consecutive-failures";

    private final AgentCatalog catalog;

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final StepRunner runner;

    private final RunPolicy policy;

    private final RunLimits limits;

    private final Clock clock;

    private final RunObserver observer;

    private final RunMemory runMemory;

    private final Compactor compactor;

    private final PromptScreen screen;

    private final RunNotice notice;

    private final RunArchive archive;

    private final KillSwitch killSwitch;

    private final HumanGate gate;

    /** A coordinator whose agents never ask a person. */
    public RunCoordinator(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner,
            RunPolicy policy, RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory,
            Compactor compactor, PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch) {
        this(catalog, memory, codec, runner, policy, limits, clock, observer, runMemory, compactor, screen, notice,
                archive, killSwitch, HumanGate.none(clock));
    }

    public RunCoordinator(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner,
            RunPolicy policy, RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory,
            Compactor compactor, PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch,
            HumanGate gate) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.runner = Objects.requireNonNull(runner, "runner");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.limits = Objects.requireNonNull(limits, "limits");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.observer = Objects.requireNonNull(observer, "observer");
        this.runMemory = Objects.requireNonNull(runMemory, "runMemory");
        this.compactor = Objects.requireNonNull(compactor, "compactor");
        this.screen = Objects.requireNonNull(screen, "screen");
        this.notice = Objects.requireNonNull(notice, "notice");
        this.archive = Objects.requireNonNull(archive, "archive");
        this.killSwitch = Objects.requireNonNull(killSwitch, "killSwitch");
        this.gate = Objects.requireNonNull(gate, "gate");
    }

    public RunLimits limits() {
        return this.limits;
    }

    /**
     * Drives one pass of the work's run and returns where it stopped. A run already in a final
     * state is returned as it is, except a screen escalation whose texts are now allowed.
     */
    @Override
    public RunResult run(RunRequest request) {
        return this.observer.observeRun(request.work(), () -> pass(request));
    }

    private RunResult pass(RunRequest request) {
        RunBoard board = new RunBoard(this.memory, this.codec, request.work());
        Optional<RunState> previous = board.state();
        if (previous.isPresent() && previous.get().status().isFinal() && !screenEscalation(previous.get())) {
            return new RunResult(previous.get(), 0);
        }
        List<ContextId> contexts = previous
                .map(state -> state.contexts().stream().map(ContextId::new).toList())
                .orElse(request.contexts());
        long started = previous.map(RunState::startedAtMillis).orElseGet(this.clock::millis);
        if (previous.isEmpty()) {
            recordGovernance(board, request);
        }
        if (this.killSwitch.engaged()) {
            return finish(board, contexts, started, RunStatus.TERMINATED, ReasonCode.KILL_SWITCH.code(), null, 0);
        }
        if (previous.isEmpty()) {
            this.runMemory.started(board, contexts);
            this.compactor.compact(board.work());
        }
        record(board, contexts, started, RunStatus.RUNNING, null, null);
        Optional<ReasonCode> blocked = screen(board);
        if (blocked.isPresent()) {
            this.observer.guardrailViolated(blocked.get());
            return finish(board, contexts, started, RunStatus.ESCALATED, blocked.get().code(), null, 0);
        }
        int stepsRun = 0;
        while (true) {
            if (this.killSwitch.engaged()) {
                return finish(board, contexts, started, RunStatus.TERMINATED, ReasonCode.KILL_SWITCH.code(), null,
                        stepsRun);
            }
            Optional<HumanGate.Stop> held = this.gate.check(board);
            if (held.isPresent()) {
                return finish(board, contexts, started, held.get(), stepsRun);
            }
            NextStep next = this.policy.next(board, this.limits);
            switch (next) {
                case NextStep.Complete complete -> {
                    this.runMemory.completed(board, contexts);
                    return finish(board, contexts, started, RunStatus.COMPLETED, null, null, stepsRun);
                }
                case NextStep.Wait wait -> {
                    return finish(board, contexts, started, RunStatus.WAITING, wait.reason(), null, stepsRun);
                }
                case NextStep.Escalate escalate -> {
                    Optional<HumanGate.Stop> asked = CLARIFICATION_ROUNDS.equals(escalate.reason())
                            ? this.gate.roundsExhausted(board) : Optional.empty();
                    if (asked.isPresent()) {
                        return finish(board, contexts, started, asked.get(), stepsRun);
                    }
                    return finish(board, contexts, started, RunStatus.ESCALATED, escalate.reason(), null, stepsRun);
                }
                case NextStep.Run<?, ?> step -> {
                    if (board.succeeded(step.key()).isPresent()) {
                        return finish(board, contexts, started, RunStatus.ESCALATED, "no-next-step",
                                step.key().value(), stepsRun);
                    }
                    Optional<String> limit = limitReached(board, step, started);
                    if (limit.isPresent()) {
                        return finish(board, contexts, started, RunStatus.TERMINATED, limit.get(), step.key().value(),
                                stepsRun);
                    }
                    stepsRun++;
                    StepOutcome<?> outcome = runStep(board, contexts, step);
                    switch (outcome) {
                        case StepOutcome.Succeeded<?> succeeded -> {
                            this.compactor.compact(board.work());
                        }
                        case StepOutcome.Failed<?> failed -> {
                            if (failed.failure().is(ReasonCode.TRACEABILITY)) {
                                this.observer.guardrailViolated(ReasonCode.TRACEABILITY);
                            }
                            Optional<HumanGate.Stop> asked = this.gate.failed(board, step.agent(), step.key(),
                                    failed.failure().reason());
                            if (asked.isPresent()) {
                                return finish(board, contexts, started, asked.get(), stepsRun);
                            }
                            return finish(board, contexts, started, RunStatus.FAILED, failed.failure().reason(),
                                    step.key().value(), stepsRun);
                        }
                        case StepOutcome.Escalated<?> escalated -> {
                            Optional<HumanGate.Stop> asked = this.gate.failed(board, step.agent(), step.key(),
                                    CONSECUTIVE_FAILURES);
                            if (asked.isPresent()) {
                                return finish(board, contexts, started, asked.get(), stepsRun);
                            }
                            return finish(board, contexts, started, RunStatus.ESCALATED, CONSECUTIVE_FAILURES,
                                    step.key().value(), stepsRun);
                        }
                        case StepOutcome.Terminated<?> terminated -> {
                            return finish(board, contexts, started, RunStatus.TERMINATED,
                                    terminated.failure().reason(), step.key().value(), stepsRun);
                        }
                        case StepOutcome.Paused<?> paused -> {
                            return finish(board, contexts, started, this.gate.paused(board, step.agent(), step.key(),
                                    paused.rule(), paused.failure().reason()), stepsRun);
                        }
                    }
                }
            }
        }
    }

    /**
     * The requirements, then each answer a person gave, oldest first, until the screen refuses one.
     * The answers a memory context brought in count as a person's: a person gave them to an earlier
     * run, whose screen may have been weaker.
     */
    private Optional<ReasonCode> screen(RunBoard board) {
        long began = this.clock.millis();
        Optional<ReasonCode> blocked = this.screen.inspect(board.requirements().orElse(""));
        for (MemoryEntry answer : board.written(MemoryId.PRIOR_QA)) {
            if (blocked.isPresent()) {
                break;
            }
            if (answer.producer().equals(Producer.human()) || ContextRunMemory.isCopy(answer.producer())) {
                blocked = this.screen.inspect(answer.payload());
            }
        }
        for (String note : board.decisionNotes()) {
            if (blocked.isPresent()) {
                break;
            }
            blocked = this.screen.inspect(note);
        }
        this.observer.screened(blocked.map(ReasonCode::code).orElse(RunObserver.ALLOWED),
                Duration.ofMillis(Math.max(0, this.clock.millis() - began)));
        return blocked;
    }

    private Optional<String> limitReached(RunBoard board, NextStep.Run<?, ?> step, long started) {
        if (this.clock.millis() - started - this.gate.waitedMillis(board) >= this.limits.maxDuration().toMillis()) {
            return Optional.of(ReasonCode.RUN_DEADLINE.code());
        }
        if (board.tokensSpent() >= this.limits.maxTokens()) {
            return Optional.of(ReasonCode.TOKEN_BUDGET.code());
        }
        if (board.attempts(step.key()).isEmpty() && board.stepsStarted() >= this.limits.maxSteps()) {
            return Optional.of(ReasonCode.STEP_LIMIT.code());
        }
        return Optional.empty();
    }

    private <I, O> StepOutcome<O> runStep(RunBoard board, List<ContextId> contexts, NextStep.Run<I, O> step) {
        AgentId id = step.agent();
        Agent<I, O> agent = this.catalog.require(id, step.inputType(), step.outputType());
        I input = step.input();
        AttemptListener listener = new AttemptListener() {
            @Override
            public void succeeded(AttemptContext attempt) {
                RunCoordinator.this.observer.stepAttempted(id, "succeeded");
            }

            @Override
            public void failed(AttemptContext attempt, StepFailure failure) {
                board.recordFailure(attempt, id, failure);
                RunCoordinator.this.observer.stepAttempted(id, failure.kind());
            }
        };
        StepOptions options = this.gate.options(board, id, step.key());
        return this.observer.observeStep(id, () -> this.runner.run(step.key(), board.history(step.key()), attempt -> {
            RunBudget budget = RunBudget.of(this.limits.maxTokens()).spend(board.tokensSpent());
            O value = agent.run(input, new AgentSession(board.work(), budget, attempt, contexts));
            if (value != null && board.succeeded(step.key()).isEmpty()) {
                board.recordSuccess(attempt, id, value);
            }
            return value;
        }, listener, options));
    }

    private RunResult finish(RunBoard board, List<ContextId> contexts, long started, RunStatus status, String reason,
            String step, int stepsRun) {
        return finish(board, contexts, started, new HumanGate.Stop(status, reason == null ? "" : reason, step, null,
                null), stepsRun);
    }

    /**
     * Records where the pass stopped, archives a completed run, and publishes the status notice. A
     * request this pass opened is sent to its inboxes only after the run is recorded waiting at it.
     */
    private RunResult finish(RunBoard board, List<ContextId> contexts, long started, HumanGate.Stop stop,
            int stepsRun) {
        RunStatus status = stop.status();
        String reason = stop.reason().isEmpty() ? null : stop.reason();
        RunState state = record(board, contexts, started, status, reason, stop.step());
        if (status == RunStatus.COMPLETED) {
            this.archive.store(board.work(), board.snapshot());
        }
        if (status == RunStatus.WAITING || status == RunStatus.COMPLETED || status == RunStatus.ESCALATED) {
            this.notice.publish(new StatusNotice(board.work(), status, reason, this.gate.statusRequest(stop)));
        }
        if (stop.opened()) {
            this.observer.humanRequested(new AgentId(stop.request().agent()), stop.request().kind(),
                    stop.request().rule());
            this.gate.notifyOpened(board.work(), stop);
        }
        return new RunResult(state, stepsRun);
    }

    private void recordGovernance(RunBoard board, RunRequest request) {
        if (request.owner().isBlank() && request.riskTier() == null) {
            return;
        }
        RiskTier tier = request.riskTier() == null ? RiskTier.LOW : request.riskTier();
        board.record(new RunGovernance(request.owner(), tier));
    }

    /** A screen refusal can be driven again. Every other final status stays as it was recorded. */
    private static boolean screenEscalation(RunState state) {
        return state.status() == RunStatus.ESCALATED && ReasonCode.of(state.reason()).filter(reason ->
                reason == ReasonCode.PROMPT_INJECTION || reason == ReasonCode.HARMFUL_REQUEST
                        || reason == ReasonCode.OUT_OF_SCOPE || reason == ReasonCode.SCREEN_UNAVAILABLE)
                .isPresent();
    }

    private RunState record(RunBoard board, List<ContextId> contexts, long started, RunStatus status, String reason,
            String step) {
        long now = Math.max(started, this.clock.millis());
        RunState state = new RunState(status, reason, step, contexts.stream().map(ContextId::value).toList(), started,
                now, board.tokensSpent(), board.stepsStarted());
        board.record(state);
        this.observer.runStatusChanged(status);
        return state;
    }
}
