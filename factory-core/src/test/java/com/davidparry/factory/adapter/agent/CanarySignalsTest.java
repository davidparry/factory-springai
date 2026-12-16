package com.davidparry.factory.adapter.agent;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.model.PromptUsage;
import com.davidparry.factory.testsupport.MutableClock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class CanarySignalsTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-13T10:00:00Z"));

    private final CanarySignals signals = new CanarySignals(this.clock, new CanarySettings(1_000,
            Duration.ofMinutes(30), Duration.ofHours(1), 3, Duration.ofMinutes(10), Duration.ofMinutes(1)));

    @Test
    void aModelIsUsedOnceTheFactoryHasCalledItAndTheFactoryIsIdleAfterItsLastCall() {
        assertThat(this.signals.used("tiny-model")).isFalse();
        assertThat(this.signals.idle(this.clock.instant().plus(Duration.ofHours(1)), Duration.ofHours(1)))
                .as("a factory that has just started counts from its start").isTrue();

        this.clock.advance(Duration.ofMinutes(30));
        this.signals.modelTokens(AgentId.READINESS, "tiny-model", new PromptUsage(10, 0, 0, 0), 5);

        assertThat(this.signals.used("tiny-model")).isTrue();
        assertThat(this.signals.used("other-model")).isFalse();
        Instant call = this.clock.instant();
        assertThat(this.signals.idle(call.plus(Duration.ofMinutes(59)), Duration.ofHours(1))).isFalse();
        assertThat(this.signals.idle(call.plus(Duration.ofHours(1)), Duration.ofHours(1))).isTrue();
    }

    @Test
    void refusalsSpikeWhenEnoughOfThemFallInTheWindow() {
        refuse("tiny-model");
        this.clock.advance(Duration.ofMinutes(6));
        refuse("tiny-model");
        this.clock.advance(Duration.ofMinutes(6));
        refuse("tiny-model");

        assertThat(this.signals.takeSpike("tiny-model")).as("the first refusal left the window").isFalse();

        refuse("tiny-model");
        refuse("other-model");

        assertThat(this.signals.takeSpike("tiny-model")).isTrue();
        assertThat(this.signals.takeSpike("tiny-model")).as("taking the mark clears it").isFalse();
        assertThat(this.signals.takeSpike("other-model")).isFalse();

        refuse("tiny-model");
        refuse("tiny-model");
        assertThat(this.signals.takeSpike("tiny-model")).as("a spike starts its count again").isFalse();
    }

    @Test
    void theSignalsNeedAClock() {
        assertThatNullPointerException().isThrownBy(() -> new CanarySignals(null, CanarySettings.defaults()))
                .withMessage("clock");
    }

    private void refuse(String model) {
        this.signals.guardrailViolated(AgentId.READINESS, model, ReasonCode.SCHEMA_INVALID);
    }
}
