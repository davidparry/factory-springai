package com.davidparry.factory.observability;

import java.time.Duration;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.testsupport.HttpProbe;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves the scrape target the whole alerting chain depends on actually serves our meters, and
 * that a Micrometer name maps to the Prometheus name the alert rules will reference.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PrometheusEndpointTest {

    @LocalServerPort
    private int port;

    @Autowired
    private MeterRegistry registry;

    @Autowired
    private FactoryMeters meters;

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
    void countsAStepsTriesAndTimesTheScreenThroughTheFactoryMeters() {
        this.meters.attempted(AgentId.READINESS, "succeeded", null);
        this.meters.screened("allowed", Duration.ofMillis(5));

        assertThat(this.probe.prometheusScrape())
                .containsPattern("app_ai_step_attempt_total\\{[^}]*outcome=\"succeeded\"[^}]*step=\"readiness\"")
                .containsPattern("app_ai_screen_seconds_count\\{[^}]*outcome=\"allowed\"");
    }

    @Test
    void stampsEveryMeterWithTheApplicationAndCloudTags() {
        Counter.builder(AppMeters.RUN_STATUS).tag("status", "completed").register(this.registry).increment();

        assertThat(this.probe.prometheusScrape())
                .contains("application=\"factory-springai\"")
                .contains("cloud=\"local\"");
    }

    @Test
    void dropsAHighCardinalityMeterInsteadOfExportingIt() {
        Counter.builder(AppMeters.RUN_STATUS).tag("sessionId", "c0ffee").register(this.registry).increment();

        assertThat(this.probe.prometheusScrape()).doesNotContain("c0ffee");
    }

    @Test
    void healthIsUp() {
        assertThat(this.probe.get("/actuator/health").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(this.probe.health()).contains("\"status\":\"UP\"");
    }
}
