package com.davidparry.factory.observability;

import java.time.Clock;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.micrometer.metrics.autoconfigure.MeterRegistryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.davidparry.factory.domain.memory.MemoryStore;

/**
 * The factory's meters and observations: the listeners that meter the board, model limits, agent
 * calls, runs and notices to people, the index of works waiting for answers that a gauge counts,
 * the observer that traces each pass of a run, its steps and its model calls on the context's
 * {@link ObservationRegistry} or a no-op one, a registry filter that drops any application meter
 * with a tag key outside {@link AppMeters#ALLOWED_TAG_KEYS}, and the {@code application} and
 * {@code cloud} tags on every meter.
 */
@Configuration(proxyBeanMethods = false)
public class ObservabilityConfig {

    @Bean
    MeterFilter denyHighCardinalityAppTags() {
        return MetricTagGuard.denyHighCardinality();
    }

    @Bean
    MeteredMemoryListener meteredMemoryListener(MeterRegistry registry) {
        return new MeteredMemoryListener(registry);
    }

    @Bean
    MeteredModelLimitsListener meteredModelLimitsListener(MeterRegistry registry) {
        return new MeteredModelLimitsListener(registry);
    }

    @Bean
    MeteredWorkflowObserver meteredWorkflowObserver(MeterRegistry registry) {
        return new MeteredWorkflowObserver(registry);
    }

    @Bean
    MeteredNoticeListener meteredNoticeListener(MeterRegistry registry) {
        return new MeteredNoticeListener(registry);
    }

    /** The index of works waiting for answers, kept by every run's passes and read by its gauge. */
    @Bean
    PendingEvaluations pendingEvaluations(MemoryStore memory, Clock clock) {
        return new PendingEvaluations(memory, clock);
    }

    /**
     * Observes on the context's {@link ObservationRegistry}, or on a no-op one when the context has
     * no unique registry.
     */
    @Bean
    ObservedWorkflowObserver observedWorkflowObserver(ObjectProvider<ObservationRegistry> registry) {
        return new ObservedWorkflowObserver(registry.getIfUnique(() -> ObservationRegistry.NOOP));
    }

    /**
     * Tags every meter with {@code application} from {@code spring.application.name} and
     * {@code cloud} from {@code factory.cloud}.
     */
    @Bean
    MeterRegistryCustomizer<MeterRegistry> commonTags(
            @Value("${spring.application.name}") String application,
            @Value("${factory.cloud}") String cloud) {
        return registry -> registry.config().commonTags("application", application, "cloud", cloud);
    }
}
