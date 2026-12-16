package com.davidparry.factory.config;

import java.time.Clock;
import java.util.List;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.agent.CanarySignals;
import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.agent.GoldenSet;
import com.davidparry.factory.adapter.agent.PackAgentFactory;
import com.davidparry.factory.adapter.agent.ReadinessCanary;
import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.ModelHealth;
import com.davidparry.factory.domain.agent.AgentBinding;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;

/**
 * The readiness canary and what it hears from the factory's agent calls. Both always exist; the
 * canary's thread starts only with {@code factory.canary.enabled}, which the application's
 * configuration sets everywhere but the local profile, because each check spends tokens on
 * readiness's models.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CanaryProperties.class)
public class CanaryConfig {

    @Bean
    CanarySignals canarySignals(CanaryProperties properties, Clock clock) {
        return new CanarySignals(clock, properties.toSettings());
    }

    @Bean
    ReadinessCanary readinessCanary(PackAgentFactory factory, GuardedChatClientFactory chatClients,
            ClasspathAgentPackLoader packs, AgentBinding<RequirementsDocument, ReadinessVerdict> readinessBinding,
            ModelHealth health, CanarySignals signals, ObjectProvider<MeterRegistry> meters, JsonMapper json,
            CanaryProperties properties, Clock clock) {
        return new ReadinessCanary(factory, chatClients, AgentSpec.compose(readiness(packs.load()), readinessBinding),
                GoldenSet.readiness(json), health, signals, meters.getIfAvailable(SimpleMeterRegistry::new), clock,
                properties.toSettings(), properties.enabled());
    }

    /** The {@code readiness} pack, which the canary's cases are replayed through. */
    static AgentPack readiness(List<AgentPack> packs) {
        for (AgentPack pack : packs) {
            if (pack.id().equals(AgentId.READINESS)) {
                return pack;
            }
        }
        throw new IllegalStateException("The canary replays the golden set through agent pack '%s', which is missing"
                .formatted(AgentId.READINESS));
    }
}
