package com.davidparry.factory.config;

import java.net.InetAddress;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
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
import com.davidparry.factory.adapter.memory.MemoryJobWorker;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.longterm.MemoryAdmissionService;
import com.davidparry.factory.domain.agent.FailureClassifier;
import com.davidparry.factory.domain.agent.Sleeper;
import com.davidparry.factory.domain.agent.StepRunner;
import com.davidparry.factory.domain.memory.Compactor;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.run.BoardMemoryJobs;
import com.davidparry.factory.domain.run.ContextRunMemory;
import com.davidparry.factory.domain.run.CopyPolicy;
import com.davidparry.factory.adapter.readiness.ApplicationSources;
import com.davidparry.factory.adapter.readiness.FolderRequirements;
import com.davidparry.factory.domain.run.HumanGate;
import com.davidparry.factory.domain.run.KillSwitch;
import com.davidparry.factory.domain.run.LeasedRunDriver;
import com.davidparry.factory.domain.run.MemoryJobs;
import com.davidparry.factory.domain.run.PassLocks;
import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.domain.run.PublicationPolicy;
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
@EnableConfigurationProperties({ RunProperties.class, GovernanceProperties.class, ApplicationsProperties.class })
public class RunConfig {

    /**
     * The order the {@link RunMemory} beans act in. A run's contexts are promoted first, because one
     * memory's failure stops the ones after it until the run resumes.
     */
    static final int CONTEXT_MEMORY = 1;

    static final int LONG_TERM_MEMORY = 2;

    static final int EPISODE_MEMORY = 3;

    /** Writes what a run learned only to the contexts its request names; off unless set. */
    static final String PUBLICATION = "factory.memory.v2.publication.enabled";

    /** Records a memory job with each run's end and does it off the pass; off unless set. */
    static final String JOBS = "factory.memory.v2.jobs.enabled";

    /** Copies an entry that several of a run's contexts hold onto its board once; off unless set. */
    static final String RETIRE_CONTEXT_COPIES = "factory.memory.v2.retire.context-copies";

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
     * {@code factory.runs.promote-slices} slices to every context the run publishes to when it
     * completes, under that context's lock.
     */
    @Bean
    @Order(CONTEXT_MEMORY)
    RunMemory contextRunMemory(ContextRepository contexts, ContextLocks locks, Clock clock, RunProperties properties,
            CopyPolicy copies) {
        return new ContextRunMemory(contexts, locks, clock,
                properties.toLimits().promoteSlices().stream().map(MemoryId::new).toList(), copies);
    }

    /**
     * What a run copies from its contexts at its first start: each context whole, unless
     * {@code factory.memory.v2.retire.context-copies} copies an entry several of them hold once.
     */
    @Bean
    CopyPolicy copyPolicy(@Value("${" + RETIRE_CONTEXT_COPIES + ":false}") boolean once) {
        return once ? CopyPolicy.once() : CopyPolicy.everyEntry();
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
            RunProperties properties, @Value("${factory.sandbox.root:target/agent-sandbox}") String sandbox) {
        return new BoardPassLocks(memory, codec, clock, sleeper, properties.passLease(), Path.of(sandbox.strip()));
    }

    /**
     * Reads the tree a run names. Local directories stay under {@code factory.applications.roots},
     * or under the process temp directory when that list is empty, and always under the sandbox.
     */
    @Bean
    ApplicationSources applicationSources(ApplicationsProperties applications,
            @Value("${factory.sandbox.root:target/agent-sandbox}") String sandbox) {
        Path cache = Path.of(System.getProperty("java.io.tmpdir"), "factory-application-sources");
        List<Path> roots = applications.rootPaths();
        return new ApplicationSources(cache, Path.of(sandbox.strip()), roots, InetAddress::getAllByName,
                applications.timeout(), applications.size());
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
            SessionRepositories repositories, PassLocks passLocks, PublicationPolicy publication, MemoryJobs jobs,
            ApplicationSources applications, @Value("${factory.sandbox.root:target/agent-sandbox}") String sandbox,
            com.davidparry.factory.adapter.assurance.Assurance assurance) {
        RunObserver observer = RunObserver.all(observers.orderedStream().toList());
        RunMemory runMemory = RunMemory.all(memories.orderedStream().toList());
        return new LeasedRunDriver(new GraphRunDriver(catalog, memory, codec, runner, properties.toLimits(), clock,
                observer, runMemory, compactor, screen, notice, archive, killSwitch, gate, requirements, repositories,
                applications, Path.of(sandbox.strip()), publication, jobs, assurance), passLocks);
    }

    /**
     * Where a run adds what it learned: every context it reads, unless
     * {@code factory.memory.v2.publication.enabled} limits it to the contexts its request names.
     */
    @Bean
    PublicationPolicy publicationPolicy(@Value("${" + PUBLICATION + ":false}") boolean requested) {
        return requested ? PublicationPolicy.requested() : PublicationPolicy.everyContext();
    }

    /** A run's end is recorded alone unless {@code factory.memory.v2.jobs.enabled} is set. */
    @Bean
    @ConditionalOnBooleanProperty(name = JOBS, havingValue = false, matchIfMissing = true)
    MemoryJobs noMemoryJobs() {
        return MemoryJobs.none();
    }

    /**
     * With {@code factory.memory.v2.jobs.enabled}, each run's end is recorded with a memory job, and
     * the run's {@link RunMemory} learns from the end through it.
     */
    @Bean
    @ConditionalOnBooleanProperty(JOBS)
    BoardMemoryJobs boardMemoryJobs(MemoryStore memory, MemoryCodec codec, Clock clock) {
        return new BoardMemoryJobs(memory, codec, clock);
    }

    /** Does the memory jobs, off the passes, in the same order of {@link RunMemory} beans a run uses. */
    @Bean
    @ConditionalOnBooleanProperty(JOBS)
    MemoryJobWorker memoryJobWorker(BoardMemoryJobs jobs, ObjectProvider<RunMemory> memories, PassLocks passLocks,
            MemoryStore memory, MemoryCodec codec) {
        return new MemoryJobWorker(jobs, RunMemory.all(memories.orderedStream().toList()), passLocks, memory, codec,
                true);
    }

    /** The same graph, read-only, so the admin API can show where a run is without driving it. */
    @Bean
    WorkflowView workflowView(MemoryStore memory, MemoryCodec codec, RunProperties properties) {
        return new WorkflowView(memory, codec, properties.toLimits());
    }

    /** The requirements file and the long-term record of every accepted requirement. */
    @Bean
    FolderRequirements requirements(MemoryAdmissionService admissions, Clock clock,
            @Value("${factory.requirements.directory:target/requirements}") String directory,
            @Value("${factory.requirements.project:Application}") String project) {
        return new FolderRequirements(Path.of(directory), project, admissions, clock);
    }

    /** A reviewer's allowance of texts the screen refused, then one more pass of the run. */
    @Bean
    ScreenOverride screenOverride(MemoryStore memory, MemoryCodec codec, PromptScreen screen, RunDriver runs,
            Clock clock) {
        return new ScreenOverride(memory, codec, screen, runs, clock);
    }
}
