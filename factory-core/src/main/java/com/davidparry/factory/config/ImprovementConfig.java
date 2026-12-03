package com.davidparry.factory.config;

import java.nio.file.Path;
import java.time.Clock;
import java.util.stream.Collectors;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import io.micrometer.core.instrument.MeterRegistry;

import com.embabel.agent.core.AgentPlatform;

import com.davidparry.factory.adapter.improvement.AgentImprovementWorkflow;
import com.davidparry.factory.adapter.improvement.GitHubChangePublisher;
import com.davidparry.factory.adapter.improvement.HttpGitHubClient;
import com.davidparry.factory.adapter.improvement.ImprovementSignal;
import com.davidparry.factory.adapter.improvement.ImprovementSteps;
import com.davidparry.factory.adapter.improvement.ImprovementWorker;
import com.davidparry.factory.adapter.improvement.InMemoryImprovementStore;
import com.davidparry.factory.adapter.improvement.LocalChangeBackfill;
import com.davidparry.factory.adapter.improvement.LocalChangeBranch;
import com.davidparry.factory.adapter.improvement.LocalChanges;
import com.davidparry.factory.adapter.improvement.ReplayRecorder;
import com.davidparry.factory.adapter.pass.AgentPacks;
import com.davidparry.factory.adapter.pass.RunStates;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow;
import com.davidparry.factory.domain.run.SecretSource;

/**
 * The replay of finished passes, recorded from Embabel's events, and the worker that judges them off
 * the factory's thread with the {@code factory-improvement} agent. The in-memory store is used unless
 * {@code factory.improvement.backend} names another one.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ImprovementProperties.class)
public class ImprovementConfig {

    @Bean
    @ConditionalOnBackend(component = BackendComponent.IMPROVEMENT, value = "memory")
    ImprovementStore improvementStore() {
        return new InMemoryImprovementStore();
    }

    @Bean
    ImprovementSignal improvementSignal() {
        return new ImprovementSignal();
    }

    /**
     * Records each pass of a run from Embabel's events, the tool calls its steps make and the
     * screen's decisions, and leaves it pending for the worker when the run waits or ends.
     */
    @Bean
    ReplayRecorder replayRecorder(ImprovementStore store, ImprovementSignal signal, RunStates states, JsonMapper json,
            Clock clock, ObjectProvider<MeterRegistry> meters, AgentPacks packs) {
        return new ReplayRecorder(store, signal, states, json, clock, meters.getIfAvailable(),
                packs.all().stream().map(pack -> pack.id().value()).collect(Collectors.toSet()));
    }

    @Bean
    ImprovementSteps improvementSteps(ImprovementStore store) {
        return new ImprovementSteps(store);
    }

    @Bean
    ImprovementWorkflow improvementWorkflow(AgentPlatform platform) {
        return new AgentImprovementWorkflow(platform);
    }

    @Bean
    ImprovementWorker.ChangePublisher changePublisher(ImprovementProperties properties, SecretSource secrets,
            JsonMapper json) {
        ImprovementProperties.Git git = properties.getGit();
        return new GitHubChangePublisher(git.isEnabled(), git.getRepository(), git.getBase(), git.getTokenSecret(),
                secrets, new HttpGitHubClient(), json);
    }

    /** The repository the process was started in. An empty workspace walks up from that directory. */
    @Bean
    LocalChanges localChanges(ImprovementProperties properties) {
        String workspace = properties.getGit().getWorkspace();
        Path start = workspace == null || workspace.isBlank() ? Path.of("") : Path.of(workspace);
        return new LocalChangeBranch(LocalChangeBranch.repository(start));
    }

    /**
     * Fills a local branch and a diff onto judgments stored before this step existed. The worker
     * stays off in tests, and this stays off with it, so a test run does not write a branch.
     */
    @Bean
    ApplicationRunner localChangeBackfill(ImprovementStore store, LocalChanges local, ImprovementProperties properties) {
        return args -> {
            if (properties.isEnabled()) {
                new LocalChangeBackfill(store, local).fill();
            }
        };
    }

    @Bean
    ImprovementWorker improvementWorker(ImprovementStore store, ImprovementWorkflow workflow,
            ImprovementWorker.ChangePublisher publisher, LocalChanges local, ImprovementSignal signal, Clock clock,
            ImprovementProperties properties) {
        return new ImprovementWorker(store, workflow, publisher, local, signal, clock, properties.retention(),
                properties.isEnabled());
    }
}
