package com.davidparry.factory.adapter.human;

import java.net.URI;
import java.net.http.HttpTimeoutException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HttpSendTest {

    private static final URI HOOK = URI.create("https://hooks.slack.com/services/T0/B0/x");

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T09:00:00Z"), ZoneOffset.UTC);

    @Test
    void aSendThatTimesOutIsWorthAnotherAttempt() {
        HttpSend http = new HttpSend(new ThrowingHttpClient(new HttpTimeoutException("request timed out")), this.clock);

        assertThat(http.post(HOOK, "application/json", "{}", Map.of()))
                .isEqualTo(new Inbox.Attempt.Retry("timeout", null));
    }

    @Test
    void anInterruptedSendStopsAndKeepsTheThreadInterrupted() {
        HttpSend http = new HttpSend(new ThrowingHttpClient(new InterruptedException()), this.clock);
        try {
            assertThat(http.post(HOOK, "application/json", "{}", Map.of()))
                    .isEqualTo(new Inbox.Attempt.Permanent("interrupted"));
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        }
        finally {
            Thread.interrupted();
        }
    }
}
