package com.davidparry.factory.observability;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

import com.davidparry.factory.domain.agent.AgentId;
import io.micrometer.observation.ObservationRegistry;

import static org.assertj.core.api.Assertions.assertThat;

class ObservabilityConfigTest {

    @Test
    void aContextWithoutAnObservationRegistryObservesOnANoOpOne() {
        ObservedWorkflowObserver observer = new ObservabilityConfig()
                .observedWorkflowObserver(new DefaultListableBeanFactory().getBeanProvider(ObservationRegistry.class));

        assertThat(observer.observeCall(AgentId.READINESS, "probe-model", () -> "text")).isEqualTo("text");
    }
}
