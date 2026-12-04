package com.davidparry.factory.config;

import java.time.Clock;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

import com.davidparry.factory.adapter.graph.GraphRunDriver;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.RetryPolicy;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepRunner;
import com.davidparry.factory.domain.run.HumanGate;
import com.davidparry.factory.domain.run.KillSwitch;
import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.domain.run.ReadinessThenDesign;
import com.davidparry.factory.domain.run.RunArchive;
import com.davidparry.factory.domain.run.RunCoordinator;
import com.davidparry.factory.domain.run.RunDriver;
import com.davidparry.factory.domain.run.RunMemory;
import com.davidparry.factory.domain.run.RunNotice;
import com.davidparry.factory.domain.run.RunObserver;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class RunConfigTest {

    private final Clock clock = Clock.systemUTC();

    @Test
    void theCoordinatorDrivesARunUnlessTheGraphEngineIsPicked() {
        assertThat(driver(null)).isInstanceOf(RunCoordinator.class);
        assertThat(driver(RunProperties.Engine.COORDINATOR)).isInstanceOf(RunCoordinator.class);
        assertThat(driver(RunProperties.Engine.GRAPH)).isInstanceOf(GraphRunDriver.class);
    }

    private RunDriver driver(RunProperties.Engine engine) {
        RunProperties properties = new RunProperties(null, null, null, null, null, null, null, null, null, null, null,
                null, null, engine);
        DefaultListableBeanFactory beans = new DefaultListableBeanFactory();
        StepRunner runner = new StepRunner(error -> new StepFailure.Fatal("unexpected", error.getMessage()),
                RetryPolicy.defaults(), this.clock, pause -> {
                });
        return new RunConfig().runDriver(catalog(), new InMemoryMemoryStore(this.clock), JsonFixtures.codec(), runner,
                new ReadinessThenDesign(), properties, this.clock, beans.getBeanProvider(RunObserver.class),
                beans.getBeanProvider(RunMemory.class), work -> {
                }, new PromptScreen(), RunNotice.none(), RunArchive.none(), new KillSwitch(false),
                HumanGate.none(this.clock));
    }

    private static AgentCatalog catalog() {
        return new AgentCatalog() {
            @Override
            public <I, O> Agent<I, O> require(AgentId id, Class<I> inputType, Class<O> outputType) {
                throw new IllegalStateException("no run is driven here");
            }

            @Override
            public Set<AgentId> registered() {
                return Set.of();
            }
        };
    }
}
