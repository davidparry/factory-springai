package com.davidparry.factory.adapter.agent;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ThreadSleeperTest {

    private final ThreadSleeper sleeper = new ThreadSleeper();

    @Test
    void noPauseReturnsAtOnceEvenWhenInterrupted() {
        Thread.currentThread().interrupt();
        try {
            this.sleeper.sleep(Duration.ZERO);
            this.sleeper.sleep(Duration.ofSeconds(-1));
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        }
        finally {
            Thread.interrupted();
        }
    }

    @Test
    void aPauseLastsAtLeastAsLongAsAsked() {
        long started = System.nanoTime();

        this.sleeper.sleep(Duration.ofMillis(5));

        assertThat(Duration.ofNanos(System.nanoTime() - started)).isGreaterThanOrEqualTo(Duration.ofMillis(5));
    }

    @Test
    void anInterruptedPauseEndsTheStepAndKeepsTheInterrupt() {
        Thread.currentThread().interrupt();
        try {
            assertThatThrownBy(() -> this.sleeper.sleep(Duration.ofMinutes(1)))
                    .isInstanceOfSatisfying(StepFailureException.class, ex -> {
                        assertThat(ex.failure()).isInstanceOf(StepFailure.Fatal.class);
                        assertThat(ex.failure().reason()).isEqualTo("interrupted");
                    });
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        }
        finally {
            Thread.interrupted();
        }
    }
}
