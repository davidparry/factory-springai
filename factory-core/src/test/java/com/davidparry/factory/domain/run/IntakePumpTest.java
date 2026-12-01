package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.messages.InMemoryRunIntake;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.RetryPolicy;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepRunner;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IntakePumpTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final InMemoryRunIntake intake = new InMemoryRunIntake();

    private final List<WorkId> ran = new ArrayList<>();

    private final IntakePump pump = new IntakePump(this.intake, this.memory, coordinator(), "Ada Lovelace");

    @Test
    void aStartAppendsRequirementsAndRuns() {
        RunResult result = this.pump.accept(new IntakeMessage(WORK, IntakeMessage.Kind.START,
                "Charge the card. AC-1: the charge is in EUR.", List.of("billing")));

        MemoryEntry entry = this.memory.visible(WORK, MemoryId.REQUIREMENTS).getFirst();
        assertThat(entry.payload()).isEqualTo("Charge the card. AC-1: the charge is in EUR.");
        assertThat(entry.producer()).isEqualTo(Producer.source("run-intake"));
        assertThat(entry.type()).isEqualTo("String");
        assertThat(result.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(result.state().contexts()).containsExactly("billing");
        assertThat(this.ran).containsExactly(WORK);
    }

    @Test
    void anAnswerAppendsPriorQaFromAHuman() {
        this.pump.accept(new IntakeMessage(WORK, IntakeMessage.Kind.ANSWER, "EUR is required.", List.of()));

        MemoryEntry entry = this.memory.visible(WORK, MemoryId.PRIOR_QA).getFirst();
        assertThat(entry.payload()).isEqualTo("EUR is required.");
        assertThat(entry.producer()).isEqualTo(Producer.human());
        assertThat(this.memory.visible(WORK, MemoryId.REQUIREMENTS)).isEmpty();
        assertThat(this.ran).containsExactly(WORK);
    }

    @Test
    void blankTextAppendsNothingAndStillRuns() {
        RunResult result = this.pump.accept(new IntakeMessage(WORK, IntakeMessage.Kind.START, "  ", List.of()));

        assertThat(this.memory.visible(WORK, MemoryId.REQUIREMENTS)).isEmpty();
        assertThat(this.memory.visible(WORK, MemoryId.PRIOR_QA)).isEmpty();
        assertThat(result.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(this.ran).containsExactly(WORK);
    }

    @Test
    void aStartWithNoOwnerAndNoDeploymentOwnerIsRefused() {
        IntakePump unowned = new IntakePump(this.intake, this.memory, coordinator(), "");

        assertThatThrownBy(() -> unowned.accept(new IntakeMessage(WORK, IntakeMessage.Kind.START, "Charge the card.",
                List.of()))).isInstanceOf(UnownedStart.class);
        assertThat(this.memory.history(WORK)).isEmpty();
    }

    @Test
    void drainHandlesEachWaitingMessageOnce() {
        this.intake.send(new IntakeMessage(WORK, IntakeMessage.Kind.START, "First.", List.of()));
        this.intake.send(new IntakeMessage(new WorkId("REQ-2"), IntakeMessage.Kind.ANSWER, "Second.", List.of()));

        assertThat(this.pump.drain(10)).isEqualTo(2);
        assertThat(this.pump.drain(10)).isZero();
        assertThat(this.ran).extracting(WorkId::value).containsExactly("REQ-1", "REQ-2");
    }

    private RunCoordinator coordinator() {
        StepRunner runner = new StepRunner(
                error -> error instanceof StepFailureException step ? step.failure()
                        : new StepFailure.Fatal("unexpected", error.getClass().getSimpleName()),
                RetryPolicy.defaults(), Clock.systemUTC(), pause -> {
                });
        AgentCatalog catalog = new AgentCatalog() {
            @Override
            public <I, O> com.davidparry.factory.domain.agent.Agent<I, O> require(AgentId id, Class<I> inputType,
                    Class<O> outputType) {
                throw new IllegalStateException("the pump test completes without an agent");
            }

            @Override
            public Set<AgentId> registered() {
                return Set.of();
            }
        };
        return new RunCoordinator(catalog, this.memory, JsonFixtures.codec(), runner,
                (board, limits) -> {
                    this.ran.add(board.work());
                    return new NextStep.Complete();
                }, RunLimits.defaults(), Clock.systemUTC(), RunObserver.none(), RunMemory.none(), work -> {
                }, new PromptScreen(), RunNotice.none(), RunArchive.none(), new KillSwitch(false));
    }
}
