package com.davidparry.factory.observability;

import java.time.Clock;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.ObservationRegistry;

import static org.assertj.core.api.Assertions.assertThat;

class ObservabilityConfigTest {

    @Test
    void aContextWithoutAnObservationRegistryObservesOnANoOpOne() {
        ObservedWorkflowObserver observer = new ObservabilityConfig()
                .observedWorkflowObserver(new DefaultListableBeanFactory().getBeanProvider(ObservationRegistry.class));

        assertThat(observer.observeCall(AgentId.READINESS, "probe-model", () -> "text")).isEqualTo("text");
    }

    @Test
    void everyMeterBeanIsBuiltFromTheRegistry() {
        ObservabilityConfig config = new ObservabilityConfig();
        SimpleMeterRegistry meters = new SimpleMeterRegistry();
        assertThat(config.denyHighCardinalityAppTags()).isNotNull();
        assertThat(config.meteredMemoryListener(meters)).isNotNull();
        assertThat(config.meteredModelLimitsListener(meters)).isNotNull();
        assertThat(config.meteredWorkflowObserver(meters)).isNotNull();
        assertThat(config.meteredNoticeListener(meters)).isNotNull();
        assertThat(config.pendingEvaluations(new InMemoryMemoryStore(Clock.systemUTC()), Clock.systemUTC())).isNotNull();
        config.commonTags("factory", "local").customize(meters);
        assertThat(meters.config()).isNotNull();
    }
}
