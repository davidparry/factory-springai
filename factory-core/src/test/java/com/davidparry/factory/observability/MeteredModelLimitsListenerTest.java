package com.davidparry.factory.observability;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.ModelRole;

import static org.assertj.core.api.Assertions.assertThat;

class MeteredModelLimitsListenerTest {

    @Test
    void countsMismatchesAsModelLimitViolations() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        MeteredModelLimitsListener listener = new MeteredModelLimitsListener(registry);

        listener.mismatch(ModelRole.DECISION, "qwen3:4b-thinking-2507-q4_K_M", true);
        listener.mismatch(ModelRole.DESIGN, "claude-sonnet-5-5", false);

        assertThat(registry.get(AppMeters.GUARDRAIL_VIOLATION).tag("rule", "model-limits").tag("step", "none")
                .tag("model", "qwen3:4b-thinking-2507-q4_K_M").tag("outcome", "disabled").counter().count())
                .isEqualTo(1);
        assertThat(registry.get(AppMeters.GUARDRAIL_VIOLATION).tag("model", "claude-sonnet-5-5")
                .tag("outcome", "mismatch").counter().count()).isEqualTo(1);
        registry.getMeters().forEach(meter -> MetricTagGuard.requireLowCardinality(meter.getId().getName(),
                meter.getId().getTags()));
    }
}
