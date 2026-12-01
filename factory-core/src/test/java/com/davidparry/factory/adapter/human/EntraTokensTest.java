package com.davidparry.factory.adapter.human;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EntraTokensTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T09:00:00Z"), ZoneOffset.UTC);

    @Test
    void anInterruptedTokenRequestIssuesNoTokenAndKeepsTheThreadInterrupted() {
        EntraTokens tokens = new EntraTokens(EntraTokens.AUTHORITY, "tenant", "client", "secret",
                new HttpSend(new ThrowingHttpClient(new InterruptedException()), this.clock), this.clock);
        try {
            assertThat(tokens.token("https://service.flow.microsoft.com//.default")).isEmpty();
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        }
        finally {
            Thread.interrupted();
        }
    }

    @Test
    void aHeldTokensStringLeavesOutItsValue() {
        assertThat(new EntraTokens.Token("eyJ0eXAi.secret", 5_000)).hasToString("Token[expiresAtMillis=5000]");
    }
}
