package com.davidparry.factory.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepOutcome;
import com.davidparry.factory.testsupport.HttpProbe;
import com.davidparry.factory.testsupport.OfflineModelLimits;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves the scrape target the whole alerting chain depends on actually serves our meters, and
 * that a Micrometer name maps to the Prometheus name the alert rules will reference.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(OfflineModelLimits.class)
class PrometheusEndpointTest {

    @LocalServerPort
    private int port;

    @Autowired
    private MeterRegistry registry;

    @Autowired
    private ObservedWorkflowObserver observer;

    private HttpProbe probe;

    @BeforeEach
    void setUp() {
        this.probe = HttpProbe.onLocalPort(this.port);
    }

    @Test
    void exposesApplicationMetersUnderTheirPrometheusNames() {
        Counter.builder(AppMeters.GUARDRAIL_VIOLATION)
                .tags(AppMeters.guardrailTags("tool-min", "decision", null, AppMeters.REFUSED))
                .register(this.registry)
                .increment();

        String body = this.probe.prometheusScrape();

        assertThat(body).contains("app_ai_guardrail_violation_total");
        assertThat(body).contains("rule=\"tool-min\"");
        assertThat(body).contains("step=\"decision\"");
    }

    @Test
    void timesAnObservedStepThroughBootsObservationRegistry() {
        this.observer.observeStep(AgentId.READINESS, () -> new StepOutcome.Succeeded<>("ready", 1));

        assertThat(this.probe.prometheusScrape())
                .containsPattern("app_ai_step_seconds_count\\{[^}]*outcome=\"succeeded\"[^}]*step=\"readiness\"");
    }

    @Test
    void stampsEveryMeterWithTheApplicationAndCloudTags() {
        Counter.builder(AppMeters.VERDICT).tag("status", "READY").register(this.registry).increment();

        assertThat(this.probe.prometheusScrape())
                .contains("application=\"factory-springai\"")
                .contains("cloud=\"local\"");
    }

    @Test
    void dropsAHighCardinalityMeterInsteadOfExportingIt() {
        Counter.builder(AppMeters.VERDICT).tag("sessionId", "c0ffee").register(this.registry).increment();

        assertThat(this.probe.prometheusScrape()).doesNotContain("c0ffee");
    }

    @Test
    void healthIsUp() {
        assertThat(this.probe.get("/actuator/health").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(this.probe.health()).contains("\"status\":\"UP\"");
    }

    @Test
    void theLocalProfileChecksEveryModelsLimitsAndShowsTheResult() {
        assertThat(this.probe.health()).contains("\"modelLimits\"")
                .contains("\"model\":\"claude-sonnet-5-5\"")
                .contains("\"model\":\"qwen3:8b-q4_K_M\"")
                .contains("\"model\":\"qwen3.6:35b-a3b-coding-mtp-q4_K_M\"")
                .contains("\"status\":\"verified\"")
                .doesNotContain("\"status\":\"skipped\"");
    }
}
