package com.davidparry.factory.config;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.pass.WaitSweeper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The schedule that expires unanswered requests: it keeps sweeping after a sweep fails, until it stops. */
class HitlSweepsTest {

    @Test
    void theSweepRunsOnItsScheduleAndOutlivesAFailedSweep() {
        WaitSweeper sweeper = mock(WaitSweeper.class);
        when(sweeper.sweep()).thenThrow(new IllegalStateException("store down")).thenReturn(2).thenReturn(0);
        HitlConfig.Sweeps sweeps = new HitlConfig.Sweeps(sweeper, Duration.ofMillis(10));

        sweeps.start();
        try {
            assertThat(sweeps.isRunning()).isTrue();
            verify(sweeper, timeout(5_000).atLeast(3)).sweep();
        }
        finally {
            sweeps.stop();
        }

        assertThat(sweeps.isRunning()).isFalse();
        sweeps.stop();
        assertThat(sweeps.isRunning()).as("stopping twice is harmless").isFalse();
        verify(sweeper, atLeast(3)).sweep();
    }
}
