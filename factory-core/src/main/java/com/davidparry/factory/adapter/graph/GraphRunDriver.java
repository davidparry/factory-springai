package com.davidparry.factory.adapter.graph;

import java.nio.file.Path;
import java.time.Clock;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import java.util.Optional;

import org.springframework.ai.agent.InteractionRequiredException;
import org.springframework.ai.agent.ResumeState;
import org.springframework.ai.agent.RunException;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.ai.agent.checkpoint.CheckpointFeature;
import org.springframework.ai.agent.checkpoint.CheckpointStore;
import org.springframework.ai.agent.graph.GraphAgent;
import org.springframework.ai.agent.graph.GraphWalker;

import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepRunner;
import com.davidparry.factory.domain.memory.BoardFence;
import com.davidparry.factory.domain.memory.Compactor;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.design.ApplicationReader;
import com.davidparry.factory.domain.readiness.RequirementsOutcome;
import com.davidparry.factory.domain.readiness.SessionRepositories;
import com.davidparry.factory.domain.run.HumanGate;
import com.davidparry.factory.domain.run.KillSwitch;
import com.davidparry.factory.domain.run.MemoryJobs;
import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.domain.run.PublicationPolicy;
import com.davidparry.factory.domain.run.RunArchive;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.domain.run.RunMemory;
import com.davidparry.factory.domain.run.RunNotice;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;

/**
 * Drives a run's pass on a Spring AI Agent graph. The {@link HumanGate}, then {@link FactoryRoute},
 * reads the next node from the board, so the graph keeps nothing of its own but the checkpoints
 * {@link BoardCheckpointStore} keeps on the board. A pass resumes after the last node that completed,
 * or routes from the start when the board has no checkpoint, as a run an earlier version left waiting
 * has none.
 *
 * <p>A run that waits for answers, or for a person, is interrupted at an
 * {@link org.springframework.ai.agent.graph.builtins.AgentNodes#interrupt interrupt} node and keeps
 * the checkpoint of the node that prepared the wait. A pass that finds the answer, the decision or the
 * expiry on the board resumes the run there with that {@link HumanReply}, through
 * {@code resumeResult}; without one, the pass enters the wait again, which interrupts the run again
 * without asking anew.
 *
 * <p>When a pass starts, hooks record the run running and screen its texts. Around every node, from
 * the outermost in, the kill switch stops the run, a step's limits terminate it, and a step that
 * succeeds compacts the board. A step's retries and backoff stay in its node, in the
 * {@link StepRunner}. A wait interrupts the run and keeps its checkpoint. Any other stop fails the run
 * with a {@link RunStop}, which is recorded here, and a run in a final status keeps no checkpoint. A
 * failure that is not a stop reaches the caller as it was thrown.
 */
public final class GraphRunDriver implements RunDriver {

    /** The walker's count is checkpointed, so it adds up over every pass of a run. */
    private static final int MAX_NODES = 10_000;

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final Wiring wiring;

    private final CheckpointStore checkpoints;

    public GraphRunDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner,
            RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory, Compactor compactor,
            PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate) {
        this(catalog, memory, codec, runner, limits, clock, observer, runMemory, compactor, screen, notice, archive,
                killSwitch, gate, RequirementsOutcome.none());
    }

    /**
     * The same driver, and {@code requirements} records a READY verdict in long-term memory and in
     * the requirements file.
     */
    public GraphRunDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner,
            RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory, Compactor compactor,
            PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate,
            RequirementsOutcome requirements) {
        this(catalog, memory, codec, runner, limits, clock, observer, runMemory, compactor, screen, notice, archive,
                killSwitch, gate, requirements, SessionRepositories.NONE);
    }

    /**
     * The same driver, and {@code repositories} checks named repositories out before the architecture
     * survey, and again before the catalog step.
     */
    public GraphRunDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner,
            RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory, Compactor compactor,
            PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate,
            RequirementsOutcome requirements, SessionRepositories repositories) {
        this(catalog, memory, codec, runner, limits, clock, observer, runMemory, compactor, screen, notice, archive,
                killSwitch, gate, requirements, repositories, ApplicationReader.NONE);
    }

    /**
     * The same driver, and {@code applications} reads the tree the technical design is written
     * against. {@link ApplicationReader#NONE} reports that the tree was not read.
     */
    public GraphRunDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner,
            RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory, Compactor compactor,
            PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate,
            RequirementsOutcome requirements, SessionRepositories repositories, ApplicationReader applications) {
        this(catalog, memory, codec, runner, limits, clock, observer, runMemory, compactor, screen, notice, archive,
                killSwitch, gate, requirements, repositories, applications, null);
    }

    /**
     * The same driver, and a run that named no application is read from {@code sandbox} plus the
     * session id, the folder that session's checkouts already use.
     */
    public GraphRunDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner,
            RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory, Compactor compactor,
            PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate,
            RequirementsOutcome requirements, SessionRepositories repositories, ApplicationReader applications,
            Path sandbox) {
        this(catalog, memory, codec, runner, limits, clock, observer, runMemory, compactor, screen, notice, archive,
                killSwitch, gate, requirements, repositories, applications, sandbox, PublicationPolicy.everyContext(),
                MemoryJobs.none());
    }

    /**
     * The same driver, and {@code publication} decides which contexts a run adds what it learned to,
     * and {@code jobs} records each run's end with the memory job it calls for.
     */
    public GraphRunDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner,
            RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory, Compactor compactor,
            PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate,
            RequirementsOutcome requirements, SessionRepositories repositories, ApplicationReader applications,
            Path sandbox, PublicationPolicy publication, MemoryJobs jobs) {
        this(catalog, memory, codec, runner, limits, clock, observer, runMemory, compactor, screen, notice, archive,
                killSwitch, gate, requirements, repositories, applications, sandbox, publication, jobs, null);
    }

    /** The same driver, and {@code assurance} marks new runs and reviews their checkpoints. */
    public GraphRunDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner,
            RunLimits limits, Clock clock, RunObserver observer, RunMemory runMemory, Compactor compactor,
            PromptScreen screen, RunNotice notice, RunArchive archive, KillSwitch killSwitch, HumanGate gate,
            RequirementsOutcome requirements, SessionRepositories repositories, ApplicationReader applications,
            Path sandbox, PublicationPolicy publication, MemoryJobs jobs,
            com.davidparry.factory.adapter.assurance.Assurance assurance) {
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.wiring = new Wiring(catalog, runner, limits, clock, observer, runMemory, compactor, screen, notice,
                archive, killSwitch, gate, requirements, repositories, applications, sandbox, publication, jobs,
                assurance);
        this.checkpoints = new BoardCheckpointStore(memory);
    }

    /**
     * Drives one pass of the work's run and returns where it stopped. A run already in a final state
     * is returned as it is, except a screen escalation whose texts are now allowed.
     */
    @Override
    public RunResult run(RunRequest request) {
        return this.wiring.observer().observeRun(request.work(), () -> pass(request));
    }

    private RunResult pass(RunRequest request) {
        BoardFence.check(this.memory, request.work());
        RunIdentification run = new RunIdentification(request.work().value(), request.work().value());
        RunBoard board = new RunBoard(BoardFence.writes(this.memory), this.codec, request.work());
        Optional<RunState> previous = board.state();
        if (previous.isPresent() && previous.get().status().isFinal() && !screenEscalation(previous.get())) {
            this.checkpoints.delete(run);
            BoardFence.check(this.memory, request.work());
            return new RunResult(previous.get(), 0);
        }
        RunPass pass = new RunPass(this.wiring, board, request, previous,
                () -> BoardFence.check(this.memory, request.work()));
        pass.recordGovernance(request);
        pass.recordApplication(request);
        pass.assure();
        if (this.wiring.killSwitch().engaged()) {
            pass.finish(RunPass.stopped(RunStatus.TERMINATED, ReasonCode.KILL_SWITCH.code(), null));
        }
        else {
            walk(pass, run, request.work().value());
        }
        pass.checkOwner();
        RunResult result = pass.result();
        if (result.status().isFinal()) {
            this.checkpoints.delete(run);
        }
        pass.checkOwner();
        return result;
    }

    private void walk(RunPass pass, RunIdentification run, String work) {
        GraphAgent<String, String> agent = agent(pass);
        Optional<HumanReply> reply = preparedWait(run).flatMap(pass::reply);
        try {
            if (reply.isPresent()) {
                agent.resumeResult(run, reply.get());
            }
            else {
                agent.result(work, run);
            }
        }
        catch (InteractionRequiredException waiting) {
            // RunLifecycleHook has recorded the run waiting at the stop the pass holds.
        }
        catch (RunException failed) {
            pass.checkOwner();
            if (!(failed.getCause() instanceof RunStop stop)) {
                // Spring AI Agent wraps only a RuntimeException a node or hook threw.
                throw (RuntimeException) failed.getCause();
            }
            pass.finish(stop.stop());
        }
    }

    /** The node that prepared the wait the run is interrupted at, when its latest checkpoint is there. */
    private Optional<String> preparedWait(RunIdentification run) {
        return Optional.ofNullable(this.checkpoints.getLatestSnapshot(run)).map(ResumeState::getName)
                .filter(FactoryGraph.PREPARING::contains);
    }

    private GraphAgent<String, String> agent(RunPass pass) {
        return GraphAgent.builder(FactoryGraph.of(pass))
                .enable(new CheckpointFeature(this.checkpoints))
                .hook(new RunLifecycleHook(pass))
                .hook(new ScreenHook(pass))
                .interceptor(new PassInterceptors.Compaction(pass))
                .interceptor(new PassInterceptors.NodeChecks(pass))
                .interceptor(new PassInterceptors.StepLimits(pass))
                .interceptor(new PassInterceptors.KillSwitch(pass))
                .attribute(GraphWalker.MAX_ITERATIONS, context -> MAX_NODES)
                .build();
    }

    /** A screen refusal can be driven again. Every other final status stays as it was recorded. */
    private static boolean screenEscalation(RunState state) {
        return state.status() == RunStatus.ESCALATED && ReasonCode.of(state.reason()).filter(reason ->
                reason == ReasonCode.PROMPT_INJECTION || reason == ReasonCode.HARMFUL_REQUEST
                        || reason == ReasonCode.OUT_OF_SCOPE || reason == ReasonCode.SCREEN_UNAVAILABLE)
                .isPresent();
    }

    /** What a pass on the graph works with. */
    record Wiring(AgentCatalog catalog, StepRunner runner, RunLimits limits, Clock clock, RunObserver observer,
            RunMemory runMemory, Compactor compactor, PromptScreen screen, RunNotice notice, RunArchive archive,
            KillSwitch killSwitch, HumanGate gate, RequirementsOutcome requirements, SessionRepositories repositories,
            ApplicationReader applications, Path sandbox, PublicationPolicy publication, MemoryJobs jobs,
            com.davidparry.factory.adapter.assurance.@Nullable Assurance assurance) {

        Wiring {
            Objects.requireNonNull(publication, "publication");
            Objects.requireNonNull(jobs, "jobs");
            Objects.requireNonNull(catalog, "catalog");
            Objects.requireNonNull(runner, "runner");
            Objects.requireNonNull(limits, "limits");
            Objects.requireNonNull(clock, "clock");
            Objects.requireNonNull(observer, "observer");
            Objects.requireNonNull(runMemory, "runMemory");
            Objects.requireNonNull(compactor, "compactor");
            Objects.requireNonNull(screen, "screen");
            Objects.requireNonNull(notice, "notice");
            Objects.requireNonNull(archive, "archive");
            Objects.requireNonNull(killSwitch, "killSwitch");
            Objects.requireNonNull(gate, "gate");
            Objects.requireNonNull(requirements, "requirements");
            Objects.requireNonNull(repositories, "repositories");
            Objects.requireNonNull(applications, "applications");
            assurance = assurance == null ? com.davidparry.factory.adapter.assurance.Assurance.NONE : assurance;
        }
    }
}
