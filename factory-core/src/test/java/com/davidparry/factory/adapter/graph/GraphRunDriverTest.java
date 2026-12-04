package com.davidparry.factory.adapter.graph;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import org.junit.jupiter.api.Test;
import org.springframework.ai.agent.RunIdentification;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.RetryPolicy;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.agent.StepRunner;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.HumanGate;
import com.davidparry.factory.domain.run.KillSwitch;
import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.domain.run.ReadinessThenDesign;
import com.davidparry.factory.domain.run.RunArchive;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunCoordinator;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.domain.run.RunMemory;
import com.davidparry.factory.domain.run.RunNotice;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.domain.run.RunRequest;
import com.davidparry.factory.domain.run.RunResult;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.MutableClock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * What the graph engine does beyond the passes {@code RunCoordinatorTest} and {@code HumanGateTest}
 * run on both engines: the checkpoints it keeps on the board, a run it takes over from the
 * coordinator or hands back, and the failures that reach its caller.
 */
class GraphRunDriverTest {

    private static final WorkId WORK = new WorkId("REQ-4");

    private static final RunIdentification RUN = new RunIdentification(WORK.value(), WORK.value());

    private static final ReadinessVerdict READY = new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(),
            List.of("AC-1"), "cited");

    private static final ReadinessVerdict UNCLEAR = new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION, 0.4,
            List.of("retention period"), List.of(), "unclear");

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-04T09:00:00Z"));

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(this.clock);

    private final JsonMemoryCodec codec = JsonFixtures.codec();

    private final BoardCheckpointStore checkpoints = new BoardCheckpointStore(this.memory);

    private final Deque<Function<AgentSession, Object>> readiness = new ArrayDeque<>();

    private final Deque<Function<AgentSession, Object>> design = new ArrayDeque<>();

    private final Map<AgentId, Integer> calls = new HashMap<>();

    private RunArchive archive = RunArchive.none();

    @Test
    void aWaitingRunKeepsTheCheckpointOfItsLastNodeAndACompletedRunKeepsNone() {
        postRequirements();
        this.readiness.add(session -> UNCLEAR);

        assertThat(graph().run(RunRequest.of(WORK)).status()).isEqualTo(RunStatus.WAITING);
        assertThat(this.checkpoints.getLatestSnapshot(RUN)).isNotNull()
                .satisfies(snapshot -> assertThat(snapshot.getName()).isEqualTo("readiness"));

        answer();
        this.readiness.add(session -> READY);
        this.design.add(session -> ComponentDraft.named("one", "ledger"));
        RunResult completed = graph().run(RunRequest.of(WORK));

        assertThat(completed.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(completed.stepsRun()).as("the second round and the four steps after it").isEqualTo(5);
        assertThat(this.checkpoints.getLatestSnapshot(RUN)).isNull();
        assertThat(this.memory.visible(WORK, MemoryId.CHECKPOINTS)).isEmpty();
    }

    @Test
    void aRunThatFailsKeepsNoCheckpoint() {
        postRequirements();
        this.readiness.add(session -> READY);
        this.design.add(session -> {
            throw new StepFailureException(new StepFailure.Fatal("unauthorized", "HTTP 401"));
        });

        RunResult failed = graph().run(RunRequest.of(WORK));

        assertThat(failed.status()).isEqualTo(RunStatus.FAILED);
        assertThat(failed.reason()).isEqualTo("unauthorized");
        assertThat(board().written(MemoryId.CHECKPOINTS)).as("the checkpoint after readiness, now hidden").hasSize(1);
        assertThat(this.memory.visible(WORK, MemoryId.CHECKPOINTS)).isEmpty();
    }

    @Test
    void aPassAfterACrashResumesFromTheCheckpointOfTheLastNodeThatCompleted() {
        postRequirements();
        this.readiness.add(session -> READY);
        this.design.add(session -> {
            throw new Crash();
        });

        assertThatThrownBy(() -> graph().run(RunRequest.of(WORK))).isInstanceOf(Crash.class);
        assertThat(board().state().orElseThrow().status()).isEqualTo(RunStatus.RUNNING);
        assertThat(this.checkpoints.getLatestSnapshot(RUN)).isNotNull()
                .satisfies(snapshot -> assertThat(snapshot.getName()).isEqualTo("readiness"));

        this.design.add(session -> ComponentDraft.named("after the restart", "ledger"));
        RunResult resumed = graph().run(RunRequest.of(WORK));

        assertThat(resumed.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(resumed.stepsRun()).isEqualTo(4);
        assertThat(this.calls).containsEntry(AgentId.READINESS, 1).containsEntry(AgentId.DESIGN_COMPONENTS, 2);
    }

    @Test
    void aRunTheCoordinatorLeftWaitingGoesOnWithoutACheckpoint() {
        postRequirements();
        this.readiness.add(session -> UNCLEAR);
        assertThat(coordinator().run(RunRequest.of(WORK)).status()).isEqualTo(RunStatus.WAITING);
        assertThat(this.checkpoints.getLatestSnapshot(RUN)).isNull();

        answer();
        this.readiness.add(session -> READY);
        this.design.add(session -> ComponentDraft.named("one", "ledger"));
        RunResult result = graph().run(RunRequest.of(WORK));

        assertThat(result.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(this.calls).containsEntry(AgentId.READINESS, 2);
        assertThat(board().succeeded(StepKey.of(AgentId.READINESS, 2))).isPresent();
    }

    @Test
    void aRunTheGraphLeftWaitingGoesOnUnderTheCoordinator() {
        postRequirements();
        this.readiness.add(session -> UNCLEAR);
        assertThat(graph().run(RunRequest.of(WORK)).status()).isEqualTo(RunStatus.WAITING);

        answer();
        this.readiness.add(session -> READY);
        this.design.add(session -> ComponentDraft.named("one", "ledger"));

        assertThat(coordinator().run(RunRequest.of(WORK)).status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(this.calls).containsEntry(AgentId.READINESS, 2);
    }

    @Test
    void aFailureThatIsNotAStopReachesTheCallerAsItWasThrown() {
        postRequirements();
        this.readiness.add(session -> READY);
        this.design.add(session -> ComponentDraft.named("one", "ledger"));
        IllegalStateException down = new IllegalStateException("the archive is down");
        this.archive = new RunArchive() {
            @Override
            public void store(WorkId work, String body) {
                throw down;
            }

            @Override
            public Optional<String> read(WorkId work) {
                return Optional.empty();
            }
        };

        assertThatThrownBy(() -> graph().run(RunRequest.of(WORK))).isSameAs(down);
    }

    private RunDriver graph() {
        return new GraphRunDriver(catalog(), this.memory, this.codec, runner(), RunLimits.defaults(), this.clock,
                RunObserver.none(), RunMemory.none(), work -> {
                }, new PromptScreen(), RunNotice.none(), this.archive, new KillSwitch(false),
                HumanGate.none(this.clock));
    }

    private RunDriver coordinator() {
        return new RunCoordinator(catalog(), this.memory, this.codec, runner(), new ReadinessThenDesign(),
                RunLimits.defaults(), this.clock, RunObserver.none(), RunMemory.none(), work -> {
                }, new PromptScreen(), RunNotice.none(), this.archive, new KillSwitch(false));
    }

    private StepRunner runner() {
        return new StepRunner(error -> error instanceof StepFailureException step ? step.failure()
                : new StepFailure.Fatal("unexpected", error.getClass().getSimpleName()), RetryPolicy.defaults(),
                this.clock, pause -> {
                });
    }

    private RunBoard board() {
        return new RunBoard(this.memory, this.codec, WORK);
    }

    private void postRequirements() {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", "Must do X. AC-1: X happens.")));
    }

    private void answer() {
        this.memory.append(WORK, this.memory.head(WORK), Producer.human(),
                List.of(new NewEntry(MemoryId.PRIOR_QA, "String", "Q: retention period? A: 90 days")));
    }

    private AgentCatalog catalog() {
        return new AgentCatalog() {
            @Override
            public <I, O> Agent<I, O> require(AgentId id, Class<I> inputType, Class<O> outputType) {
                return new Agent<>() {
                    @Override
                    public AgentId id() {
                        return id;
                    }

                    @Override
                    public Class<I> inputType() {
                        return inputType;
                    }

                    @Override
                    public Class<O> outputType() {
                        return outputType;
                    }

                    @Override
                    public O run(I input, AgentSession session) {
                        GraphRunDriverTest.this.calls.merge(id, 1, Integer::sum);
                        return outputType.cast(answer(id, session));
                    }
                };
            }

            @Override
            public Set<AgentId> registered() {
                return Set.of(AgentId.READINESS, AgentId.DESIGN_COMPONENTS, AgentId.DESIGN_RISKS,
                        AgentId.DESIGN_TASK_PLAN, AgentId.TRACEABILITY);
            }
        };
    }

    private Object answer(AgentId id, AgentSession session) {
        if (id.equals(AgentId.READINESS)) {
            return this.readiness.removeFirst().apply(session);
        }
        if (id.equals(AgentId.DESIGN_COMPONENTS)) {
            return this.design.removeFirst().apply(session);
        }
        if (id.equals(AgentId.DESIGN_RISKS)) {
            return new RiskList(List.of("scope"));
        }
        if (id.equals(AgentId.DESIGN_TASK_PLAN)) {
            return new TaskPlan(List.of(new TaskPlan.Task("t1", "AC-1", "do the work")));
        }
        return new TraceabilityReport(List.of("AC-1"));
    }

    /** Stands in for the process dying mid-step: not a failure the step runner can classify. */
    static final class Crash extends Error {

        Crash() {
            super("The process stopped mid-step", null, false, false);
        }
    }
}
