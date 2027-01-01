package com.davidparry.factory.adapter.messages;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.domain.run.IntakePump;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IntakePollerTest {

    private final IntakePump pump = mock(IntakePump.class);

    private final List<Duration> pauses = new CopyOnWriteArrayList<>();

    @Test
    void aFailedPollWaitsLongerThanAnEmptyOne() throws InterruptedException {
        when(this.pump.drain(10)).thenThrow(new IllegalStateException("queue down")).thenReturn(0);
        CountDownLatch twoPauses = new CountDownLatch(2);
        IntakePoller poller = new IntakePoller(this.pump, recording(twoPauses));

        poller.start();
        try {
            assertThat(twoPauses.await(10, TimeUnit.SECONDS)).isTrue();
        }
        finally {
            poller.stop();
        }

        assertThat(this.pauses.subList(0, 2)).containsExactly(Duration.ofMillis(500), Duration.ofMillis(200));
        assertThat(poller.isRunning()).isFalse();
    }

    @Test
    void aPollCutShortByStoppingEndsTheLoopWithoutAPause() throws InterruptedException {
        CountDownLatch draining = new CountDownLatch(1);
        CountDownLatch ended = new CountDownLatch(1);
        when(this.pump.drain(10)).thenAnswer(invocation -> {
            draining.countDown();
            try {
                Thread.sleep(Duration.ofMinutes(1));
                return 0;
            }
            catch (InterruptedException ex) {
                throw new IllegalStateException("interrupted while polling", ex);
            }
            finally {
                ended.countDown();
            }
        });
        IntakePoller poller = new IntakePoller(this.pump, recording(new CountDownLatch(0)));

        poller.start();
        assertThat(draining.await(10, TimeUnit.SECONDS)).isTrue();
        poller.stop();

        assertThat(ended.await(10, TimeUnit.SECONDS)).isTrue();
        assertThat(this.pauses).isEmpty();
    }

    @Test
    void aPollThatAcceptedWorkDoesNotPause() throws InterruptedException {
        CountDownLatch accepted = new CountDownLatch(1);
        when(this.pump.drain(10)).thenAnswer(invocation -> {
            accepted.countDown();
            return 1;
        });
        IntakePoller poller = new IntakePoller(this.pump, recording(new CountDownLatch(0)));

        poller.start();
        try {
            assertThat(accepted.await(10, TimeUnit.SECONDS)).isTrue();
        }
        finally {
            poller.stop();
        }

        assertThat(this.pauses).isEmpty();
    }

    @Test
    void stoppingAPollerThatNeverStartedIsHarmless() {
        IntakePoller poller = new IntakePoller(this.pump, recording(new CountDownLatch(0)));

        poller.stop();

        assertThat(poller.isRunning()).isFalse();
    }

    private Sleeper recording(CountDownLatch latch) {
        return pause -> {
            this.pauses.add(pause);
            latch.countDown();
            LockSupport.parkNanos(Duration.ofMillis(1).toNanos());
        };
    }
}
