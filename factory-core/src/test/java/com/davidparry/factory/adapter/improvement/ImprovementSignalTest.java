package com.davidparry.factory.adapter.improvement;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ImprovementSignalTest {

    @Test
    void anInterruptedWaitReturnsAtOnceAndKeepsTheInterrupt() {
        long start = System.nanoTime();
        Thread.currentThread().interrupt();
        try {
            new ImprovementSignal().await(Duration.ofMinutes(1));

            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        }
        finally {
            Thread.interrupted();
        }
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(30));
    }
}
