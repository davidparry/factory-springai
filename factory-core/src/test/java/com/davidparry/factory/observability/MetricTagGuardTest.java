package com.davidparry.factory.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * The plan forbids session ids and prompt text in labels. This is the test that enforces it.
 */
class MetricTagGuardTest {

    /**
     * Allow-listed keys pass on any application meter: {@code rule}, {@code step} and {@code tool}
     * here, although {@code guardrailTags} gives a real violation {@code model} and {@code outcome}
     * rather than {@code tool}.
     */
    @Test
    void acceptsTheDocumentedGuardrailTagKeys() {
        assertThatCode(() -> MetricTagGuard.requireLowCardinality(AppMeters.GUARDRAIL_VIOLATION,
                Tags.of("rule", "tool-min", "step", "decision", "tool", "searchRequirements")))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsASessionIdLabel() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> MetricTagGuard.requireLowCardinality(AppMeters.RUN_STATUS,
                        Tags.of("status", "READY", "sessionId", "c0ffee")))
                .withMessageContaining("sessionId")
                .withMessageContaining("high-cardinality");
    }

    @Test
    void rejectsPromptTextAsALabel() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> MetricTagGuard.requireLowCardinality(AppMeters.SCHEMA_RETRY,
                        Tags.of("prompt", "the full requirement text")));
    }

    @Test
    void reportsEveryOffendingKeyNotJustTheFirst() {
        assertThat(MetricTagGuard.disallowedTagKeys(AppMeters.RUN_STATUS,
                Tags.of("sessionId", "1", "requirementId", "2", "step", "decision")))
                .containsExactlyInAnyOrder("sessionId", "requirementId");
    }

    @Test
    void leavesMetersOutsideTheApplicationPrefixAlone() {
        assertThat(MetricTagGuard.disallowedTagKeys("gen_ai.client.operation", Tags.of("anything", "goes"))).isEmpty();
        assertThatCode(() -> MetricTagGuard.requireLowCardinality("jvm.memory.used", Tags.of("id", "G1 Eden Space")))
                .doesNotThrowAnyException();
    }

    @Test
    void theRegistryFilterDropsTheMeterRatherThanFailingTheRequest() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        registry.config().meterFilter(MetricTagGuard.denyHighCardinality());

        Counter.builder(AppMeters.RUN_STATUS).tag("sessionId", "c0ffee").register(registry).increment();
        Counter.builder(AppMeters.RUN_STATUS).tag("status", "READY").register(registry).increment();

        assertThat(registry.find(AppMeters.RUN_STATUS).tag("sessionId", "c0ffee").counter()).isNull();
        assertThat(registry.find(AppMeters.RUN_STATUS).tag("status", "READY").counter()).isNotNull();
    }
}
