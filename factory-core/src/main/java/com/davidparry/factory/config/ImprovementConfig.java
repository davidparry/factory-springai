package com.davidparry.factory.config;

import java.nio.file.Path;
import java.time.Clock;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.agent.ContextSettings;
import com.davidparry.factory.adapter.graph.GraphImprovementWorkflow;
import com.davidparry.factory.adapter.improvement.GitHubChangePublisher;
import com.davidparry.factory.adapter.improvement.HttpGitHubClient;
import com.davidparry.factory.adapter.improvement.ImprovementRunObserver;
import com.davidparry.factory.adapter.improvement.ImprovementSignal;
import com.davidparry.factory.adapter.improvement.ImprovementWorker;
import com.davidparry.factory.adapter.improvement.InMemoryImprovementStore;
import com.davidparry.factory.adapter.improvement.LocalChangeBackfill;
import com.davidparry.factory.adapter.improvement.LocalChangeBranch;
import com.davidparry.factory.adapter.improvement.LocalChanges;
import com.davidparry.factory.adapter.improvement.Replay;
import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.TokenEstimators;
import com.davidparry.factory.backend.BackendComponent;
import com.davidparry.factory.backend.ConditionalOnBackend;
import com.davidparry.factory.domain.agent.FailureClassifier;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.domain.run.ScreenListener;
import com.davidparry.factory.domain.run.SecretSource;

import io.micrometer.core.instrument.MeterRegistry;

/**
 * The replay of finished passes and the worker that judges them off the factory's thread. The
 * in-memory store is used unless {@code factory.improvement.backend} names another one.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ImprovementProperties.class)
public class ImprovementConfig {

    @Bean
    @ConditionalOnBackend(component = BackendComponent.IMPROVEMENT, value = "memory")
    ImprovementStore improvementStore() {
        return new InMemoryImprovementStore();
    }

    /** Sends later recordings to the selected store. */
    @Bean
    ReplayBinding replayBinding(ImprovementStore store) {
        return new ReplayBinding(store);
    }

    @Bean
    ImprovementSignal improvementSignal() {
        return new ImprovementSignal();
    }

    /** Outermost run observer, so the pass is open around screening and every agent call. */
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    RunObserver improvementRunObserver(ImprovementStore store, ImprovementSignal signal,
            ObjectProvider<MeterRegistry> meters) {
        return new ImprovementRunObserver(store, signal, meters.getIfAvailable());
    }

    @Bean
    ScreenListener improvementScreen() {
        return Replay::screen;
    }

    @Bean
    ImprovementWorkflow improvementWorkflow(GuardedChatClientFactory chatClients, ClasspathAgentPackLoader packs,
            ImprovementStore store, TokenEstimators estimators, ContextSettings settings, FailureClassifier failures) {
        return new GraphImprovementWorkflow(chatClients, packs, store, estimators, settings, failures);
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

    /** Binds the replay to its store when the context starts. */
    public static final class ReplayBinding {

        public ReplayBinding(ImprovementStore store) {
            Replay.use(store);
        }
    }
}
