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
        assertThat(AppMeters.VERDICT).isEqualTo("app.ai.verdict");
        assertThat(AppMeters.CLARIFICATION_ROUND).isEqualTo("app.ai.clarification.round");
        assertThat(AppMeters.REQUIREMENTS_PENDING_EVALUATION).isEqualTo("app.ai.requirements.pending.evaluation");
        assertThat(AppMeters.MEMORY_WRITE).isEqualTo("app.ai.memory.write");
        assertThat(AppMeters.CONTEXT_TOKENS).isEqualTo("app.ai.context.tokens");
        assertThat(AppMeters.STEP_ATTEMPT).isEqualTo("app.ai.step.attempt");
        assertThat(AppMeters.RUN_STATUS).isEqualTo("app.ai.run.status");
        assertThat(AppMeters.MODEL_ROUTE).isEqualTo("app.ai.model.route");
        assertThat(AppMeters.MODEL_COST).isEqualTo("app.ai.model.cost");
        assertThat(AppMeters.MODEL_TOKENS).isEqualTo("app.ai.model.tokens");
        assertThat(AppMeters.MCP_CALL).isEqualTo("app.ai.mcp.call");
        assertThat(AppMeters.MCP_CALL_DURATION).isEqualTo("app.ai.mcp.call.duration");
        assertThat(AppMeters.SCREEN).isEqualTo("app.ai.screen");
        assertThat(AppMeters.CANARY).isEqualTo("app.ai.canary");
    }

    @Test
    void everyApplicationMeterSharesThePrefixTheCardinalityFilterLooksFor() {
        assertThat(AppMeters.GUARDRAIL_VIOLATION).startsWith(AppMeters.PREFIX);
        assertThat(AppMeters.SCHEMA_RETRY).startsWith(AppMeters.PREFIX);
        assertThat(AppMeters.VERDICT).startsWith(AppMeters.PREFIX);
        assertThat(AppMeters.CLARIFICATION_ROUND).startsWith(AppMeters.PREFIX);
        assertThat(AppMeters.REQUIREMENTS_PENDING_EVALUATION).startsWith(AppMeters.PREFIX);
        assertThat(AppMeters.MEMORY_WRITE).startsWith(AppMeters.PREFIX);
        assertThat(AppMeters.CONTEXT_TOKENS).startsWith(AppMeters.PREFIX);
        assertThat(AppMeters.STEP_ATTEMPT).startsWith(AppMeters.PREFIX);
        assertThat(AppMeters.RUN_STATUS).startsWith(AppMeters.PREFIX);
        assertThat(AppMeters.MODEL_ROUTE).startsWith(AppMeters.PREFIX);
        assertThat(AppMeters.MODEL_COST).startsWith(AppMeters.PREFIX);
        assertThat(AppMeters.MODEL_TOKENS).startsWith(AppMeters.PREFIX);
        assertThat(AppMeters.MCP_CALL).startsWith(AppMeters.PREFIX);
        assertThat(AppMeters.MCP_CALL_DURATION).startsWith(AppMeters.PREFIX);
        assertThat(AppMeters.SCREEN).startsWith(AppMeters.PREFIX);
        assertThat(AppMeters.CANARY).startsWith(AppMeters.PREFIX);
    }
}
