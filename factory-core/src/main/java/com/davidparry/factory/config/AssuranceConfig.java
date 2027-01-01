package com.davidparry.factory.config;

import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.ResourcePatternResolver;

import com.davidparry.factory.adapter.agent.PackAgentFactory;
import com.davidparry.factory.adapter.assurance.Assurance;
import com.davidparry.factory.adapter.assurance.AssuranceListener;
import com.davidparry.factory.adapter.assurance.JudgeGate;
import com.davidparry.factory.adapter.assurance.Lessons;
import com.davidparry.factory.adapter.assurance.RubricCatalog;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.CandidateSource;
import com.davidparry.factory.domain.assurance.Assessment;
import com.davidparry.factory.domain.assurance.JudgeBrief;
import com.davidparry.factory.domain.assurance.SecurityScanner;
import com.davidparry.factory.domain.improvement.FindingCandidates;
import com.davidparry.factory.domain.improvement.FindingStore;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.observability.AppMeters;

import io.micrometer.core.instrument.MeterRegistry;
import tools.jackson.databind.json.JsonMapper;

/**
 * Judging and security review. {@code factory.assurance.enabled} turns both on; with it off, runs
 * keep the route they had and no output is judged.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SecurityReviewProperties.class)
public class AssuranceConfig {

    @Bean
    FindingStore findingStore(MemoryStore memory, MemoryCodec codec) {
        return new FindingStore(memory, codec);
    }

    @Bean
    Lessons lessons(FindingStore findings) {
        return new Lessons(findings);
    }

    /** Open findings for the agents that plan and build, capped and screened by the prompt screen. */
    @Bean
    CandidateSource findingCandidates(FindingStore findings, PromptScreen screen) {
        return new FindingCandidates(findings, PLANNED, work -> scope(findings, work),
                text -> screen.inspect(text).isEmpty());
    }

    /** The application the run works on, read from its board in the same memory the findings use. */
    private static String scope(FindingStore findings, com.davidparry.factory.domain.memory.WorkId work) {
        return com.davidparry.factory.adapter.assurance.Lessons.scope(
                new com.davidparry.factory.domain.run.RunBoard(findings.memory(), findings.codec(), work));
    }

    private static final java.util.Set<String> PLANNED = java.util.Set.of(
            com.davidparry.factory.domain.agent.AgentId.DESIGN_COMPONENTS.value(),
            com.davidparry.factory.domain.agent.AgentId.DESIGN_TECHNICAL.value(),
            com.davidparry.factory.domain.agent.AgentId.DEVELOPMENT_IMPLEMENT.value(),
            com.davidparry.factory.domain.agent.AgentId.TESTS_SCENARIOS.value());

    @Bean
    AssuranceListener assuranceListener(ObjectProvider<MeterRegistry> meters) {
        MeterRegistry registry = meters.getIfAvailable();
        if (registry == null) {
            return AssuranceListener.NONE;
        }
        return new AssuranceListener() {
            @Override
            public void judged(com.davidparry.factory.domain.assurance.Judged judged) {
                registry.counter(AppMeters.JUDGED, "step", judged.agent(), "outcome",
                        judged.accepted() ? "accepted" : "rejected").increment();
            }

            @Override
            public void unjudged(String agent, String reason) {
                registry.counter(AppMeters.UNJUDGED, "step", agent, "outcome", reason).increment();
            }

            @Override
            public void reviewed(com.davidparry.factory.domain.assurance.SecurityReport report) {
                registry.counter(AppMeters.SECURITY_REVIEW, "step", report.checkpoint(), "outcome",
                        report.blocked() ? "blocked" : "clear").increment();
            }

            @Override
            public void violated(com.davidparry.factory.domain.assurance.Violation violation) {
                registry.counter(AppMeters.VIOLATION, "step", violation.kind(), "outcome", violation.severity())
                        .increment();
            }
        };
    }

    @Bean
    Assurance assurance(AgentCatalog catalog, MemoryCodec codec, PromptScreen screen, Lessons lessons,
            AssuranceListener listener, SecurityScanner scanner, ClasspathAgentPacks packs,
            SecurityReviewProperties review, @Value("${factory.assurance.enabled:true}") boolean enabled) {
        if (!enabled) {
            return Assurance.NONE;
        }
        List<AgentPack> loaded = packs.load();
        boolean pack = loaded.stream().filter(agent -> AgentId.SECURITY_REVIEW.equals(agent.id())).findFirst()
                .map(AgentPack::autoApprove).orElse(true);
        return new Assurance(catalog, codec, screen, lessons, listener, scanner, Assurance.permissions(loaded),
                review.on() && pack);
    }

    /**
     * The gate the agents judge through, installed when assurance is on. A run that started before it
     * was on carries no marker, so the gate lets its outputs straight through.
     */
    @Bean
    org.springframework.beans.factory.SmartInitializingSingleton assuranceGate(PackAgentFactory factory,
            ResourcePatternResolver resources, JsonMapper json, AgentCatalog catalog, MemoryStore memory,
            MemoryCodec codec, PromptScreen screen, Lessons lessons, AssuranceListener listener,
            @Value("${factory.assurance.enabled:true}") boolean enabled,
            @Value("${factory.assurance.rounds:2}") int rounds,
            @Value("${factory.assurance.budget:40000}") long budget) {
        return () -> {
            if (enabled) {
                factory.gate(new JudgeGate(new RubricCatalog(resources, json).load(),
                        () -> catalog.require(AgentId.QUALITY_JUDGE, JudgeBrief.class, Assessment.class), memory, codec,
                        screen, lessons, listener, new JudgeGate.Settings(rounds, budget)));
            }
        };
    }

    /** The packs, loaded once for the permissions and the finding scope. */
    @Bean
    ClasspathAgentPacks classpathAgentPacks(com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader loader) {
        return loader::load;
    }

    /** The loaded packs. */
    public interface ClasspathAgentPacks {

        List<AgentPack> load();
    }
}
