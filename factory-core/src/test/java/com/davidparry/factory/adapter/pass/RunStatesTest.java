package com.davidparry.factory.adapter.pass;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.retry.NonTransientAiException;

import com.embabel.agent.core.AgentProcess;
import com.embabel.agent.core.AgentProcessStatusCode;
import com.embabel.agent.core.Usage;

import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A run's state read from processes in the states a scripted run does not reach. */
class RunStatesTest {

    private static final Instant NOW = Instant.parse("2026-12-01T09:00:00Z");

    private final RunStates states = new RunStates(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void aStuckProcessEscalatesBecauseAPersonHasToStepIn() {
        RunState state = this.states.of(process(AgentProcessStatusCode.STUCK, null));

        assertThat(state.status()).isEqualTo(RunStatus.ESCALATED);
        assertThat(state.reason()).isEqualTo("no-next-step");
    }

    @Test
    void aFailedProcessNamesWhatFailedIt() {
        assertThat(this.states.of(process(AgentProcessStatusCode.FAILED,
                new NonTransientAiException("401 - unauthorized"))).reason()).isEqualTo("unauthorized");
        assertThat(this.states.of(process(AgentProcessStatusCode.FAILED, "no throwable")).reason())
                .isEqualTo("unexpected");
        assertThat(this.states.of(process(AgentProcessStatusCode.FAILED, null)).status()).isEqualTo(RunStatus.FAILED);
    }

    @Test
    void aProcessTerminatedWithoutAPolicyStoppedAtItsStepLimit() {
        RunState state = this.states.of(process(AgentProcessStatusCode.TERMINATED, null));

        assertThat(state.status()).isEqualTo(RunStatus.TERMINATED);
        assertThat(state.reason()).isEqualTo("step-limit");
    }

    @Test
    void aProcessCompletedWithoutAnOutcomeCompletedAndOneNotStartedRuns() {
        RunState completed = this.states.of(process(AgentProcessStatusCode.COMPLETED, null));

        assertThat(completed.status()).isEqualTo(RunStatus.COMPLETED);
        assertThat(completed.reason()).isNull();
        assertThat(completed.startedAtMillis()).as("a process with no start began now").isEqualTo(NOW.toEpochMilli());
        assertThat(completed.contexts()).isEmpty();
        assertThat(completed.tokensSpent()).isZero();
        assertThat(this.states.of(process(AgentProcessStatusCode.NOT_STARTED, null)).status())
                .isEqualTo(RunStatus.RUNNING);
    }

    @Test
    void aRunsTokensAndStepsAreWhatItsProcessUsedAndTried() {
        AgentProcess process = process(AgentProcessStatusCode.KILLED, null);
        when(process.usage()).thenReturn(new Usage(null, null, null));
        when(process.last(RunStart.class)).thenReturn(new RunStart(NOW.minusSeconds(60).toEpochMilli(),
                List.of("billing")));

        RunState killed = this.states.of(process);

        assertThat(killed.status()).isEqualTo(RunStatus.TERMINATED);
        assertThat(killed.reason()).isEqualTo("kill-switch");
        assertThat(killed.tokensSpent()).as("a usage that counted nothing").isZero();
        assertThat(killed.contexts()).containsExactly("billing");
        assertThat(killed.startedAtMillis()).isEqualTo(NOW.minusSeconds(60).toEpochMilli());
    }

    private static AgentProcess process(AgentProcessStatusCode status, Object failure) {
        AgentProcess process = mock(AgentProcess.class);
        when(process.getStatus()).thenReturn(status);
        when(process.getFailureInfo()).thenReturn(failure);
        when(process.objectsOfType(StepAttempt.class)).thenReturn(List.of());
        return process;
    }
}
