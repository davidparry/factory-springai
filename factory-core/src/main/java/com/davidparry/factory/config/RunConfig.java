package com.davidparry.factory.config;

import java.nio.file.Path;
import java.time.Clock;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import com.davidparry.factory.adapter.agent.ThreadSleeper;
import com.davidparry.factory.adapter.graph.GraphRunDriver;
import com.davidparry.factory.adapter.graph.WorkflowView;
import com.davidparry.factory.adapter.llm.ProviderFailureClassifier;
import com.davidparry.factory.adapter.llm.Providers;
import com.davidparry.factory.adapter.memory.BoardPassLocks;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.longterm.AdmissionGates;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.agent.FailureClassifier;
import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.domain.agent.StepRunner;
import com.davidparry.factory.domain.memory.Compactor;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.run.ContextRunMemory;
import com.davidparry.factory.adapter.readiness.ApplicationSources;
import com.davidparry.factory.adapter.readiness.FolderRequirements;
import com.davidparry.factory.domain.run.HumanGate;
import com.davidparry.factory.domain.run.KillSwitch;
import com.davidparry.factory.domain.run.LeasedRunDriver;
import com.davidparry.factory.domain.run.PassLocks;
import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.domain.run.RunArchive;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunMemory;
import com.davidparry.factory.domain.run.RunNotice;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.domain.readiness.SessionRepositories;
import com.davidparry.factory.domain.run.ScreenOverride;

/**
 * Runs: how a step's failures are classified and retried, what a run may spend, the
 * {@link RunDriver} that drives the run, and the memory contexts a run reads and adds to.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({ RunProperties.class, GovernanceProperties.class })
public class RunConfig {

    /**
     * The order the {@link RunMemory} beans act in. A run's contexts are promoted first, because one
     * memory's failure stops the ones after it until the run resumes.
     */
    static final int CONTEXT_MEMORY = 1;

    static final int LONG_TERM_MEMORY = 2;

    @Bean
    FailureClassifier failureClassifier(Providers providers) {
        return new ProviderFailureClassifier(providers);
    }

    @Bean
    Sleeper sleeper() {
        return new ThreadSleeper();
    }

    @Bean
    StepRunner stepRunner(FailureClassifier classifier, RunProperties properties, Clock clock, Sleeper sleeper) {
        return new StepRunner(classifier, properties.toRetryPolicy(), clock, sleeper);
    }

    /**
     * Copies each memory context onto a run's board at its first start, and adds the entries of the
     * {@code factory.runs.promote-slices} slices to every context when the run completes.
     */
    @Bean
    @Order(CONTEXT_MEMORY)
    RunMemory contextRunMemory(ContextRepository contexts, Clock clock, RunProperties properties) {
        return new ContextRunMemory(contexts, clock,
                properties.toLimits().promoteSlices().stream().map(MemoryId::new).toList());
    }

    /** This process's kill switch, engaged at startup when {@code factory.governance.kill-switch} is set. */
    @Bean
    KillSwitch killSwitch(GovernanceProperties governance) {
        return new KillSwitch(governance.killSwitchEngaged());
    }

    /**
     * One pass of a work at a time, across every instance that shares the board store, each holding
     * the work's turn for {@code factory.runs.lease} between renewals.
     */
    @Bean
    BoardPassLocks passLocks(MemoryStore memory, MemoryCodec codec, Clock clock, Sleeper sleeper,
            RunProperties properties) {
        return new BoardPassLocks(memory, codec, clock, sleeper, properties.passLease());
    }

    /**
     * The {@link GraphRunDriver}: readiness first, with clarification rounds until the requirements
     * are ready, then design and traceability, on a Spring AI Agent graph that keeps its checkpoints
     * on the board. Its passes of one work take turns in {@code passLocks}, and a pass's time is
     * measured once it has its turn.
     */
    @Bean
    RunDriver runDriver(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, StepRunner runner,
            RunProperties properties, Clock clock, ObjectProvider<RunObserver> observers,
            ObjectProvider<RunMemory> memories, Compactor compactor, PromptScreen screen, RunNotice notice,
            RunArchive archive, KillSwitch killSwitch, HumanGate gate, FolderRequirements requirements,
            SessionRepositories repositories, PassLocks passLocks,
            @Value("${factory.sandbox.root:target/agent-sandbox}") String sandbox) {
        RunObserver observer = RunObserver.all(observers.orderedStream().toList());
        RunMemory runMemory = RunMemory.all(memories.orderedStream().toList());
        return new LeasedRunDriver(new GraphRunDriver(catalog, memory, codec, runner, properties.toLimits(), clock,
                observer, runMemory, compactor, screen, notice, archive, killSwitch, gate, requirements, repositories,
                ApplicationSources.reader(), Path.of(sandbox)), passLocks);
    }

    /** The same graph, read-only, so the admin API can show where a run is without driving it. */
    @Bean
    WorkflowView workflowView(MemoryStore memory, MemoryCodec codec, RunProperties properties) {
        return new WorkflowView(memory, codec, properties.toLimits());
    }

    /** The requirements file and the long-term record of every accepted requirement. */
    @Bean
    FolderRequirements requirements(AdmissionGates gates, ContextLocks locks, Clock clock,
            @Value("${factory.requirements.directory:target/requirements}") String directory,
            @Value("${factory.requirements.project:Application}") String project) {
        return new FolderRequirements(Path.of(directory), project, gates, locks, clock);
    }

    /** A reviewer's allowance of texts the screen refused, then one more pass of the run. */
    @Bean
    ScreenOverride screenOverride(MemoryStore memory, MemoryCodec codec, PromptScreen screen, RunDriver runs,
            Clock clock) {
        return new ScreenOverride(memory, codec, screen, runs, clock);
    }
}
