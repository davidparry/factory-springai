package com.davidparry.factory.observability;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.config.MeterFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.micrometer.metrics.autoconfigure.MeterRegistryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.davidparry.factory.adapter.pass.RunStates;

/**
 * The factory's meters: the listener that meters runs, their steps, models and people's requests,
 * the one that meters notices to people, a registry filter that drops any application meter with a
 * tag key outside {@link AppMeters#ALLOWED_TAG_KEYS}, and the {@code application} and {@code cloud}
 * tags on every meter. Spans for each run, action, model call and tool call are Embabel's, from its
 * observability starter.
 */
@Configuration(proxyBeanMethods = false)
public class ObservabilityConfig {

    @Bean
    MeterFilter denyHighCardinalityAppTags() {
        return MetricTagGuard.denyHighCardinality();
    }

    /** The factory's meters, which hear both what its steps report and what Embabel publishes. */
    @Bean
    FactoryMeters factoryMeters(MeterRegistry registry, RunStates states) {
        return new FactoryMeters(registry, states);
    }

    @Bean
    MeteredNoticeListener meteredNoticeListener(MeterRegistry registry) {
        return new MeteredNoticeListener(registry);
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
