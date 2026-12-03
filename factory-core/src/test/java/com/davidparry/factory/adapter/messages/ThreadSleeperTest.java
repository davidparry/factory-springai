package com.davidparry.factory.adapter.messages;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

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
    void anInterruptedPauseFailsAndKeepsTheInterrupt() {
        Thread.currentThread().interrupt();
        try {
            assertThatIllegalStateException().isThrownBy(() -> this.sleeper.sleep(Duration.ofMinutes(1)))
                    .withMessage("the pause was interrupted")
                    .withCauseInstanceOf(InterruptedException.class);
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        }
        finally {
            Thread.interrupted();
        }
    }
}
