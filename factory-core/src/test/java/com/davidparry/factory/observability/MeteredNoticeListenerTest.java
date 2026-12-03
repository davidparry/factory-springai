package com.davidparry.factory.observability;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.pass.RunStates;
import com.davidparry.factory.domain.agent.AgentId;

import static org.assertj.core.api.Assertions.assertThat;

/** A person's part in a run: requests, decisions, the wait, and each notice, by low-cardinality tags only. */
class MeteredNoticeListenerTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    MeteredNoticeListenerTest() {
        this.registry.config().meterFilter(MetricTagGuard.denyHighCardinality());
    }

    @Test
    void eachNoticeIsCountedByInboxTypeOutcomeAndError() {
        MeteredNoticeListener listener = new MeteredNoticeListener(this.registry);

        listener.notice("slack", "delivered", "none");
        listener.notice("slack", "delivered", "none");
        listener.notice("teams", "failed", "http-429");

        assertThat(this.registry.get(AppMeters.HUMAN_NOTICE).tags("type", "slack", "outcome", "delivered", "error",
                "none").counter().count()).isEqualTo(2);
        assertThat(this.registry.get(AppMeters.HUMAN_NOTICE).tags("type", "teams", "outcome", "failed", "error",
                "http-429").counter().count()).isEqualTo(1);
    }

    @Test
    void requestsDecisionsAndTheWaitAreMeteredByKindRuleAndOutcome() {
        FactoryMeters observer = new FactoryMeters(this.registry, new RunStates(Clock.systemUTC()));

        observer.humanRequested(AgentId.DESIGN_COMPONENTS, "review", "always");
        observer.humanDecided("review", "approve", Duration.ofMinutes(5));
        observer.humanDecided("review", "approve", Duration.ofMinutes(15));

        assertThat(this.registry.get(AppMeters.HUMAN_REQUEST).tags("step", "design.components", "type", "review",
                "rule", "always").counter().count()).isEqualTo(1);
        assertThat(this.registry.get(AppMeters.HUMAN_DECISION).tags("type", "review", "outcome", "approve").counter()
                .count()).isEqualTo(2);
        assertThat(this.registry.get(AppMeters.HUMAN_WAIT).tags("type", "review", "outcome", "approve").timer()
                .totalTime(TimeUnit.MINUTES)).isEqualTo(20.0);
    }
}
