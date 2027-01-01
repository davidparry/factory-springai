package com.davidparry.factory.config;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.LazyInitializationBeanFactoryPostProcessor;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.davidparry.factory.adapter.memory.InMemoryContextLocks;
import com.davidparry.factory.adapter.readiness.ApplicationSources;
import com.davidparry.factory.adapter.memory.InMemoryContextRepository;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.MemoryJobWorker;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.run.BoardMemoryJobs;
import com.davidparry.factory.domain.run.CopyPolicy;
import com.davidparry.factory.domain.run.MemoryJobs;
import com.davidparry.factory.domain.run.PublicationPolicy;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

/** The memory flags of runs, each off unless set. Only the beans a test asks for are made. */
class RunConfigTest {

    private static final List<ContextId> READ = List.of(new ContextId("factory"), new ContextId("project:ledger"));

    private static final List<ContextId> ASKED = List.of(new ContextId("project:ledger"));

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(RunConfig.class)
            .withBean(LazyInitializationBeanFactoryPostProcessor.class)
            .withBean(Clock.class, Clock::systemUTC)
            .withBean(MemoryStore.class, () -> new InMemoryMemoryStore(Clock.systemUTC()))
            .withBean(MemoryCodec.class, JsonFixtures::codec)
            .withBean(ContextRepository.class, InMemoryContextRepository::new)
            .withBean(ContextLocks.class, InMemoryContextLocks::new);

    @Test
    void aRunPublishesToEveryContextItReadsAndRecordsItsEndAloneUnlessTheFlagsAreSet() {
        this.runner.run(context -> {
            assertThat(context.getBean(PublicationPolicy.class).targets(READ, ASKED)).isEqualTo(READ);
            assertThat(context.getBean(MemoryJobs.class)).isNotInstanceOf(BoardMemoryJobs.class);
            assertThat(context).doesNotHaveBean(MemoryJobWorker.class);
        });
        this.runner.withPropertyValues(RunConfig.PUBLICATION + "=false", RunConfig.JOBS + "=false").run(context -> {
            assertThat(context.getBean(PublicationPolicy.class).targets(READ, ASKED)).isEqualTo(READ);
            assertThat(context).doesNotHaveBean(BoardMemoryJobs.class).doesNotHaveBean(MemoryJobWorker.class);
        });
    }

    @Test
    void aRunCopiesEachContextWholeUnlessTheFlagCopiesAnEntryTheyShareOnce() {
        ContextEntry shared = new ContextEntry(MemoryId.PRIOR_QA, "String", "Q: currency? A: EUR", "human:alex", 0);

        this.runner.run(context -> assertThat(context.getBean(CopyPolicy.class)
                .copies(List.of(shared), List.of(shared))).containsExactly(shared));
        this.runner.withPropertyValues(RunConfig.RETIRE_CONTEXT_COPIES + "=true").run(context -> assertThat(
                context.getBean(CopyPolicy.class).copies(List.of(shared), List.of(shared))).isEmpty());
    }

    @Test
    void withTheFlagsSetARunPublishesWhereItAsksAndEachEndLeavesAJobThatAWorkerDoes() {
        this.runner.withPropertyValues(RunConfig.PUBLICATION + "=true", RunConfig.JOBS + "=true").run(context -> {
            assertThat(context.getBean(PublicationPolicy.class).targets(READ, ASKED)).isEqualTo(ASKED);
            assertThat(context.getBeansOfType(MemoryJobs.class).values()).singleElement()
                    .isInstanceOf(BoardMemoryJobs.class);
            assertThat(context.getBean(MemoryJobWorker.class).isRunning()).as("started with the context").isTrue();
        });
    }

    @Test
    void aRunReadsAnApplicationThroughTheConfiguredSources() {
        this.runner.run(context -> assertThat(context.getBean(ApplicationSources.class)).isNotNull());
    }
}
