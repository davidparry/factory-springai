package com.davidparry.factory.config;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.memory.InMemoryEpisodeRepository;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.domain.agent.AgentContract;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.CandidateSource;
import com.davidparry.factory.domain.episodic.EpisodeCandidates;
import com.davidparry.factory.domain.episodic.EpisodeRecorder;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.episodic.RepresentativeSelector;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.run.RunMemory;

/**
 * Episodes: the scope they are kept under, the store {@code factory.memory.episodes.backend} names,
 * in this process unless it names another, and, with {@code factory.memory.v2.episodes.enabled}, the
 * recorder that writes one for each step of a run that ended and the candidates that offer them to
 * each agent whose pack has an {@code episodes} block. The recorder learns from the run's memory job,
 * so it records nothing without {@code factory.memory.v2.jobs.enabled}. A staged block's episodes
 * reach only the prompts of the agents {@code factory.memory.v2.compose.agents} names.
 */
@Configuration(proxyBeanMethods = false)
public class EpisodeConfig {

    static final String EPISODES = "factory.memory.v2.episodes.enabled";

    /** Whose memory this instance keeps: the tenant and factory configured, and the requirements' project. */
    @Bean
    MemoryScope memoryScope(@Value("${factory.memory.scope.tenant:default}") String tenant,
            @Value("${factory.memory.scope.factory:factory}") String factory,
            @Value("${factory.requirements.project:Application}") String project) {
        return new MemoryScope(tenant, factory, project, null);
    }

    @Bean
    @ConditionalOnBackend(component = BackendComponent.EPISODES, value = "memory")
    EpisodeRepository episodeRepository() {
        return new InMemoryEpisodeRepository();
    }

    /** Records each finished run's episodes after its contexts and long-term memory have learned from it. */
    @Bean
    @Order(RunConfig.EPISODE_MEMORY)
    @ConditionalOnBooleanProperty(EPISODES)
    RunMemory episodeRecorder(EpisodeRepository episodes, MemoryScope scope, ClasspathAgentPackLoader packs) {
        return new EpisodeRecorder(episodes, scope, contractVersions(packs.load()));
    }

    /** Offers each agent whose pack reads episodes the ones the selector picks from its partition. */
    @Bean
    @ConditionalOnBooleanProperty(EPISODES)
    CandidateSource episodeCandidates(EpisodeRepository episodes, MemoryScope scope) {
        return new EpisodeCandidates(episodes, scope, new RepresentativeSelector());
    }

    /** Each pack's contract version; an agent with no pack is on version 1. */
    static ToIntFunction<AgentId> contractVersions(List<AgentPack> packs) {
        Map<AgentId, Integer> versions = new HashMap<>();
        packs.forEach(pack -> versions.put(pack.id(), pack.contract().version()));
        return agent -> versions.getOrDefault(agent, AgentContract.defaults().version());
    }
}
