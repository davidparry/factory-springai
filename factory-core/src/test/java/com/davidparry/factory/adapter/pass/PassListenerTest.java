package com.davidparry.factory.adapter.pass;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ReasonCode;

import static org.assertj.core.api.Assertions.assertThatNoException;

class PassListenerTest {

    @Test
    void theListenerWithoutMetersHearsEveryReportAndKeepsNothing() {
        PassListener none = PassListener.none();
        AgentId agent = new AgentId("design.components");

        assertThatNoException().isThrownBy(() -> {
            none.screened("allowed", Duration.ofMillis(3));
            none.attempted(agent, "succeeded", "");
            none.guardrailViolated(PassListener.RUN, ReasonCode.TOKEN_BUDGET);
            none.humanRequested(agent, "review", "high-risk");
            none.humanDecided("review", "approved", Duration.ofMinutes(2));
            none.mcpCalled("design.components", "glossary", "traced");
        });
    }
}
