package com.davidparry.factory.observability;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.advisor.observation.DefaultAdvisorObservationConvention;
import org.springframework.ai.chat.client.observation.DefaultChatClientObservationConvention;
import org.springframework.ai.chat.observation.DefaultChatModelObservationConvention;
import org.springframework.ai.observation.conventions.AiObservationMetricNames;
import org.springframework.ai.tool.observation.DefaultToolCallingObservationConvention;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pins the metric names the Prometheus rules and Grafana dashboard are built on.
 *
 * <p>A Spring AI upgrade that renames an observation would otherwise leave every alert silently
 * evaluating against nothing. This test turns that into a build failure.
 *
 * <p>The names come from the observation conventions rather than the {@code ObservationDocumentation}
 * enums: those return {@code null} from {@code getName()} because they delegate to a convention.
 */
class MeterNamesTest {

    @Test
    void springAiObservationNamesAreUnchanged() {
        assertThat(DefaultChatModelObservationConvention.DEFAULT_NAME).isEqualTo("gen_ai.client.operation");
        assertThat(DefaultChatClientObservationConvention.DEFAULT_NAME).isEqualTo("spring.ai.chat.client");
        assertThat(DefaultAdvisorObservationConvention.DEFAULT_NAME).isEqualTo("spring.ai.advisor");
        assertThat(DefaultToolCallingObservationConvention.DEFAULT_NAME).isEqualTo("spring.ai.tool");
    }

    @Test
    void conventionsReportTheSameNameTheyDocument() {
        assertThat(new DefaultChatModelObservationConvention().getName())
                .isEqualTo(DefaultChatModelObservationConvention.DEFAULT_NAME);
        assertThat(new DefaultChatClientObservationConvention().getName())
                .isEqualTo(DefaultChatClientObservationConvention.DEFAULT_NAME);
        assertThat(new DefaultAdvisorObservationConvention().getName())
                .isEqualTo(DefaultAdvisorObservationConvention.DEFAULT_NAME);
        assertThat(new DefaultToolCallingObservationConvention().getName())
                .isEqualTo(DefaultToolCallingObservationConvention.DEFAULT_NAME);
    }

    /**
     * Token usage is registered under its metric name. Duration is not: the model-call timer takes
     * the observation name, {@code gen_ai.client.operation} (Prometheus
     * {@code gen_ai_client_operation_seconds}), and {@code AiObservationMetricNames.OPERATION_DURATION}
     * is never registered. {@code ReviewOllamaIT} shows both on a real Ollama call.
     */
    @Test
    void tokenUsageMeterNameIsUnchanged() {
        assertThat(AiObservationMetricNames.TOKEN_USAGE.value()).isEqualTo("gen_ai.client.token.usage");
    }

    @Test
    void applicationMeterNamesAreUnchanged() {
        assertThat(AppMeters.GUARDRAIL_VIOLATION).isEqualTo("app.ai.guardrail.violation");
        assertThat(AppMeters.SCHEMA_RETRY).isEqualTo("app.ai.schema.retry");
        assertThat(AppMeters.MEMORY_WRITE).isEqualTo("app.ai.memory.write");
        assertThat(AppMeters.MEMORY_EVENT).isEqualTo("app.ai.memory.event");
        assertThat(AppMeters.STEP_ATTEMPT).isEqualTo("app.ai.step.attempt");
        assertThat(AppMeters.RUN_STATUS).isEqualTo("app.ai.run.status");
        assertThat(AppMeters.MCP_CALL).isEqualTo("app.ai.mcp.call");
        assertThat(AppMeters.SCREEN).isEqualTo("app.ai.screen");
        assertThat(AppMeters.HUMAN_REQUEST).isEqualTo("app.ai.human.request");
        assertThat(AppMeters.HUMAN_DECISION).isEqualTo("app.ai.human.decision");
        assertThat(AppMeters.HUMAN_NOTICE).isEqualTo("app.ai.human.notice");
        assertThat(AppMeters.HUMAN_WAIT).isEqualTo("app.ai.human.wait");
    }

    @Test
    void everyApplicationMeterSharesThePrefixTheCardinalityFilterLooksFor() {
        assertThat(java.util.List.of(AppMeters.GUARDRAIL_VIOLATION, AppMeters.SCHEMA_RETRY, AppMeters.MEMORY_WRITE,
                AppMeters.MEMORY_EVENT, AppMeters.STEP_ATTEMPT, AppMeters.RUN_STATUS, AppMeters.MCP_CALL,
                AppMeters.SCREEN, AppMeters.HUMAN_REQUEST, AppMeters.HUMAN_DECISION, AppMeters.HUMAN_NOTICE,
                AppMeters.HUMAN_WAIT)).allMatch(name -> name.startsWith(AppMeters.PREFIX));
    }
}
