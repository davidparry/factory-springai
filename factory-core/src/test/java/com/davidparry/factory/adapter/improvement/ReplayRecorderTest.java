package com.davidparry.factory.adapter.improvement;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.api.event.AgentProcessPausedEvent;
import com.embabel.agent.api.event.AgentProcessStuckEvent;
import com.embabel.agent.api.event.LlmRequestEvent;
import com.embabel.agent.api.event.LlmResponseEvent;
import com.embabel.agent.api.event.ProcessKilledEvent;
import com.embabel.agent.core.Agent;
import com.embabel.agent.core.AgentProcess;
import com.embabel.agent.core.AgentProcessStatusCode;
import com.embabel.chat.Message;
import com.embabel.chat.MessageRole;

import com.davidparry.factory.adapter.pass.FactoryPass;
import com.davidparry.factory.adapter.pass.RunStates;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.run.ScreenDecision;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** A run's replay from the events and calls a factory pass makes, on processes Embabel would hand over. */
class ReplayRecorderTest {

    private static final Instant NOW = Instant.parse("2026-12-01T09:00:00Z");

    private final InMemoryImprovementStore store = new InMemoryImprovementStore();

    @AfterEach
    void leaveNoCurrentProcess() {
        AgentProcess.Companion.remove();
    }

    @Test
    void aPassThatPausesGetsStuckOrIsKilledIsLeftPendingForTheWorker() {
        ReplayRecorder recorder = recorder(this.store);
        for (String run : List.of("paused", "stuck", "killed")) {
            AgentProcess process = factoryPass(run, AgentProcessStatusCode.KILLED);
            AgentProcess.Companion.set(process);
            recorder.heard(new ScreenDecision(false, "allowed", null, "Invoices carry tax.", null));
            recorder.onProcessEvent(switch (run) {
                case "paused" -> new AgentProcessPausedEvent(process);
                case "stuck" -> new AgentProcessStuckEvent(process);
                default -> new ProcessKilledEvent(process);
            });
        }

        assertThat(this.store.list()).hasSize(3).allSatisfy(pass -> assertThat(pass.state()).isEqualTo("PENDING"));
    }

    @Test
    void aModelReplyIsRecordedAsTextOrJsonOrElseAsItPrints() {
        ReplayRecorder recorder = recorder(this.store);
        AgentProcess process = factoryPass("work-1", AgentProcessStatusCode.COMPLETED);

        recorder.onProcessEvent(reply(process, "readiness", "{\"status\":\"READY\"}"));
        recorder.onProcessEvent(reply(process, "a-tool-loop", new Unprintable()));
        recorder.onProcessEvent(new AgentProcessPausedEvent(process));

        List<ReplayTurn> turns = this.store.turns(this.store.list().getFirst().id());
        assertThat(turns).extracting(ReplayTurn::kind).containsExactly(TurnKind.MODEL, TurnKind.MODEL, TurnKind.METRICS);
        assertThat(turns.getFirst().agent()).isEqualTo("readiness");
        assertThat(turns.getFirst().attempt()).isEqualTo(1);
        assertThat(turns.getFirst().payload()).contains("USER\nJudge these requirements.").endsWith(
                "reply:\n{\"status\":\"READY\"}");
        assertThat(turns.get(1).agent()).as("an interaction that is not a pack's agent").isNull();
        assertThat(turns.get(1).attempt()).isNull();
        assertThat(turns.get(1).payload()).endsWith("reply:\nunprintable");
    }

    @Test
    void aTurnTheStoreRefusesIsDroppedAndAPassWithNoTurnsIsDiscarded() {
        ImprovementStore refusing = mock(ImprovementStore.class);
        UUID pass = UUID.randomUUID();
        when(refusing.open(any(), any())).thenReturn(pass);
        doThrow(new IllegalStateException("store down")).when(refusing).append(any(), any());
        when(refusing.turns(pass)).thenReturn(List.of());
        ReplayRecorder recorder = recorder(refusing);
        AgentProcess process = factoryPass("work-1", AgentProcessStatusCode.COMPLETED);

        recorder.onProcessEvent(reply(process, "readiness", "ready"));
        recorder.onProcessEvent(new AgentProcessStuckEvent(process));

        verify(refusing).discard(pass);
        verify(refusing, never()).finish(any(), any(), any());
    }

    @Test
    void aPassTheStoreCannotFinishIsLoggedAndTheRunGoesOn() {
        ImprovementStore failing = mock(ImprovementStore.class);
        UUID pass = UUID.randomUUID();
        when(failing.open(any(), any())).thenReturn(pass);
        when(failing.turns(pass)).thenReturn(List.of(new ReplayTurn(1, "readiness", 1, null, "decision-model",
                TurnKind.MODEL, "reply: ready")));
        doThrow(new IllegalStateException("store down")).when(failing).finish(any(), any(), any());
        ReplayRecorder recorder = recorder(failing);
        AgentProcess process = factoryPass("work-1", AgentProcessStatusCode.COMPLETED);

        recorder.onProcessEvent(reply(process, "readiness", "ready"));
        recorder.onProcessEvent(new ProcessKilledEvent(process));
        recorder.onProcessEvent(new ProcessKilledEvent(process));

        verify(failing).finish(any(), any(RunStatus.class), any());
    }

    @Test
    void callsOutsideAFactoryPassAreNotRecorded() {
        ImprovementStore unused = mock(ImprovementStore.class);
        ReplayRecorder recorder = recorder(unused);

        recorder.called("design.components", "glossary", "{}", "raw", "shown");
        recorder.heard(new ScreenDecision(false, "allowed", "", "Invoices carry tax.", ""));
        AgentProcess improvement = mock(AgentProcess.class, RETURNS_DEEP_STUBS);
        when(improvement.getAgent().getName()).thenReturn(ImprovementAgent.NAME);
        AgentProcess.Companion.set(improvement);
        recorder.called("improvement.draft", "glossary", "{}", "raw", "shown");
        recorder.onProcessEvent(new AgentProcessPausedEvent(improvement));

        verifyNoInteractions(unused);
    }

    private ReplayRecorder recorder(ImprovementStore into) {
        return new ReplayRecorder(into, new ImprovementSignal(), new RunStates(Clock.fixed(NOW, ZoneOffset.UTC)),
                JsonMapper.builder().build(), Clock.fixed(NOW, ZoneOffset.UTC), null, Set.of("readiness"));
    }

    private static AgentProcess factoryPass(String id, AgentProcessStatusCode status) {
        AgentProcess process = mock(AgentProcess.class);
        Agent agent = mock(Agent.class);
        when(agent.getName()).thenReturn(FactoryPass.NAME);
        when(process.getAgent()).thenReturn(agent);
        when(process.getId()).thenReturn(id);
        when(process.getStatus()).thenReturn(status);
        when(process.objectsOfType(StepAttempt.class)).thenReturn(List.of());
        return process;
    }

    @SuppressWarnings("unchecked")
    private static LlmResponseEvent<Object> reply(AgentProcess process, String interaction, Object response) {
        LlmRequestEvent<?> request = mock(LlmRequestEvent.class, RETURNS_DEEP_STUBS);
        Message message = mock(Message.class);
        when(message.getRole()).thenReturn(MessageRole.USER);
        when(message.getContent()).thenReturn("Judge these requirements.");
        when(request.getInteraction().getId()).thenReturn(interaction);
        when(request.getMessages()).thenReturn(List.of(message));
        when(request.getLlmMetadata().getName()).thenReturn("decision-model");
        LlmResponseEvent<Object> event = mock(LlmResponseEvent.class);
        when(event.getAgentProcess()).thenReturn(process);
        when(event.getRequest()).thenReturn((LlmRequestEvent) request);
        when(event.getResponse()).thenReturn(response);
        return event;
    }

    /** A reply Jackson has no way to write. */
    private static final class Unprintable {

        public String getText() {
            throw new IllegalStateException("not printable");
        }

        @Override
        public String toString() {
            return "unprintable";
        }
    }
}
