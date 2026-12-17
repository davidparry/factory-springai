package com.davidparry.factory.domain.run;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.messages.InMemoryRunIntake;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class IntakePumpTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final InMemoryRunIntake intake = new InMemoryRunIntake();

    private final List<WorkId> ran = new ArrayList<>();

    private final List<RunRequest> requests = new ArrayList<>();

    private final IntakePump pump = new IntakePump(this.intake, this.memory, driver(), "Ada Lovelace");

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
        assertThat(new SessionIndex(this.memory).find(WORK.value()))
                .contains(new SessionIndex.SessionRef(WORK.value(), null));
    }

    @Test
    void anAnswerAppendsPriorQaFromAHuman() {
        this.pump.accept(new IntakeMessage(WORK, IntakeMessage.Kind.ANSWER, "EUR is required.", List.of()));

        MemoryEntry entry = this.memory.visible(WORK, MemoryId.PRIOR_QA).getFirst();
        assertThat(entry.payload()).isEqualTo("EUR is required.");
        assertThat(entry.producer()).isEqualTo(Producer.human());
        assertThat(this.memory.visible(WORK, MemoryId.REQUIREMENTS)).isEmpty();
        assertThat(this.ran).containsExactly(WORK);
        assertThat(new SessionIndex(this.memory).list()).isEmpty();
    }

    @Test
    void blankTextAppendsNothingAndStillRuns() {
        RunResult result = this.pump.accept(new IntakeMessage(WORK, IntakeMessage.Kind.START, "  ", List.of()));

        assertThat(this.memory.visible(WORK, MemoryId.REQUIREMENTS)).isEmpty();
        assertThat(this.memory.visible(WORK, MemoryId.PRIOR_QA)).isEmpty();
        assertThat(new SessionIndex(this.memory).find(WORK.value())).isPresent();
        assertThat(result.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(this.ran).containsExactly(WORK);
    }

    @Test
    void aStartWithNoOwnerAndNoDeploymentOwnerIsRefused() {
        IntakePump unowned = new IntakePump(this.intake, this.memory, driver(), "");

        assertThatThrownBy(() -> unowned.accept(new IntakeMessage(WORK, IntakeMessage.Kind.START, "Charge the card.",
                List.of()))).isInstanceOf(UnownedStart.class);
        assertThatThrownBy(() -> new IntakePump(this.intake, this.memory, driver(), null).accept(new IntakeMessage(WORK,
                IntakeMessage.Kind.START, "Charge the card.", List.of()))).isInstanceOf(UnownedStart.class);
        assertThat(this.memory.history(WORK)).isEmpty();
    }

    @Test
    void aCheckRefusesWhatAcceptWouldWithoutWritingOrRunning() {
        IntakePump unowned = new IntakePump(this.intake, this.memory, driver(), "");
        WorkId seen = SeenDeliveries.work("alert\nabc123");

        assertThatThrownBy(() -> this.pump.check(start(seen))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Work ids starting with intake-seen- are reserved");
        assertThatThrownBy(() -> this.pump.accept(start(seen))).hasMessage(
                "Work ids starting with intake-seen- are reserved");
        assertThatThrownBy(() -> this.pump.check(start(HumanLinks.work("abc"))))
                .hasMessage("Work ids starting with human-link- are reserved");
        assertThatThrownBy(() -> this.pump.check(start(SessionIndex.WORK)))
                .hasMessage("The work id factory-sessions is reserved");
        assertThatThrownBy(() -> this.pump.accept(start(SessionIndex.WORK)))
                .hasMessage("The work id factory-sessions is reserved");
        assertThatThrownBy(() -> this.pump.check(start(BoardMemoryJobs.WORK)))
                .hasMessage("The work id factory-memory-jobs is reserved");
        assertThatThrownBy(() -> this.pump.accept(start(BoardMemoryJobs.WORK)))
                .hasMessage("The work id factory-memory-jobs is reserved");
        assertThatThrownBy(() -> this.pump.check(start(PassLocks.board(WORK))))
                .hasMessage("Work ids starting with pass-lease- are reserved");
        assertThatThrownBy(() -> this.pump.accept(start(PassLocks.board(WORK))))
                .hasMessage("Work ids starting with pass-lease- are reserved");
        assertThatThrownBy(() -> unowned.check(start(WORK))).isInstanceOf(UnownedStart.class);
        unowned.check(new IntakeMessage(WORK, IntakeMessage.Kind.ANSWER, "EUR.", List.of()));
        this.pump.check(start(WORK));

        assertThat(this.memory.history(seen)).isEmpty();
        assertThat(this.memory.history(WORK)).isEmpty();
        assertThat(this.ran).isEmpty();
    }

    @Test
    void aStartKeepsTheOwnerAndTierItNamesAndOneNamingNeitherRunsLowForTheDeploymentOwner() {
        this.pump.accept(new IntakeMessage(WORK, IntakeMessage.Kind.START, "Charge the card.", List.of(), "Grace Hopper",
                RiskTier.HIGH));
        this.pump.accept(start(new WorkId("REQ-2")));

        assertThat(this.requests).extracting(RunRequest::owner, RunRequest::riskTier)
                .containsExactly(tuple("Grace Hopper", RiskTier.HIGH), tuple("Ada Lovelace", RiskTier.LOW));
    }

    @Test
    void aStartPassesTheContextsItAsksToPublishToOnToItsRun() {
        this.pump.accept(new IntakeMessage(WORK, IntakeMessage.Kind.START, "Charge the card.",
                List.of("factory", "project:ledger"), "", null, "", List.of("project:ledger")));
        this.pump.accept(start(new WorkId("REQ-2")));

        assertThat(this.requests).extracting(RunRequest::publishTo).containsExactly(
                List.of(new ContextId("project:ledger")), List.of());
    }

    @Test
    void drainHandlesEachWaitingMessageOnce() {
        this.intake.send(new IntakeMessage(WORK, IntakeMessage.Kind.START, "First.", List.of()));
        this.intake.send(new IntakeMessage(new WorkId("REQ-2"), IntakeMessage.Kind.ANSWER, "Second.", List.of()));

        assertThat(this.pump.drain(10)).isEqualTo(2);
        assertThat(this.pump.drain(10)).isZero();
        assertThat(this.ran).extracting(WorkId::value).containsExactly("REQ-1", "REQ-2");
    }

    private static IntakeMessage start(WorkId work) {
        return new IntakeMessage(work, IntakeMessage.Kind.START, "Charge the card.", List.of());
    }

    /** Completes every pass at once: the pump hands a work to its driver and does not choose a step. */
    private RunDriver driver() {
        return request -> {
            this.ran.add(request.work());
            this.requests.add(request);
            return new RunResult(new RunState(RunStatus.COMPLETED, null, null,
                    request.contexts().stream().map(ContextId::value).toList(), 0, 0, 0, 0), 0);
        };
    }
}
