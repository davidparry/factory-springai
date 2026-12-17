package com.davidparry.factory.config;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.CandidateSource;
import com.davidparry.factory.domain.agent.ManifestPolicy;
import com.davidparry.factory.domain.agent.MemoryComposer;
import com.davidparry.factory.domain.agent.MemoryRollout;
import com.davidparry.factory.domain.longterm.LongTermMemory;

/**
 * The {@link MemoryComposer} that builds each agent call's memory pack, what the call's attempt
 * keeps of it, and which agents' prompts hold what their packs' staged blocks offer.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ComposeProperties.class)
public class MemoryPackConfig {

    /** Records each attempt's memory-pack manifest with it; off unless set. */
    static final String MANIFESTS = "factory.memory.v2.manifests.enabled";

    /**
     * What each call's memory is drawn from: the board, then long-term facts, then any
     * {@link CandidateSource} a module adds as a bean, in bean order. With
     * {@code factory.memory.v2.manifests.enabled}, each attempt is written with its pack's manifest.
     * Only the agents {@code factory.memory.v2.compose.agents} names see what a staged block offers.
     */
    @Bean
    MemoryComposer memoryComposer(LongTermMemory longTerm, ObjectProvider<CandidateSource> sources,
            @Value("${" + MANIFESTS + ":false}") boolean manifests, ComposeProperties compose,
            ClasspathAgentPackLoader packs) {
        return MemoryComposer.standard(longTerm, sources.orderedStream().toList(),
                manifests ? ManifestPolicy.onAttempt() : ManifestPolicy.none(),
                compose.agents().isEmpty() ? MemoryRollout.none() : rollout(compose.agents(), packs.load()));
    }

    /** The agents {@code named}, each of which must have a pack, so a misspelt id stops the factory. */
    static MemoryRollout rollout(List<String> named, List<AgentPack> packs) {
        Set<AgentId> known = packs.stream().map(AgentPack::id).collect(Collectors.toSet());
        Set<AgentId> agents = new LinkedHashSet<>();
        for (String name : named) {
            AgentId agent = new AgentId(name.strip());
            if (!known.contains(agent)) {
                throw new IllegalStateException(
                        "factory.memory.v2.compose.agents names '%s', which no agent pack defines".formatted(agent));
            }
            agents.add(agent);
        }
        return new MemoryRollout(agents);
    }
}
