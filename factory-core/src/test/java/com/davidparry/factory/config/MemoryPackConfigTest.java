package com.davidparry.factory.config;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.AttemptReport;
import com.davidparry.factory.domain.agent.CandidateOffer;
import com.davidparry.factory.domain.agent.CandidateSource;
import com.davidparry.factory.domain.agent.CandidateTraits;
import com.davidparry.factory.domain.agent.ContextCandidate;
import com.davidparry.factory.domain.agent.ContextPlanner;
import com.davidparry.factory.domain.agent.ContextRequest;
import com.davidparry.factory.domain.agent.MemoryComposer;
import com.davidparry.factory.domain.agent.MemoryPack;
import com.davidparry.factory.domain.agent.MemoryPackManifest.Omission;
import com.davidparry.factory.domain.agent.MemoryQuery;
import com.davidparry.factory.domain.agent.MemorySelector;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.agent.OfferedCandidate;
import com.davidparry.factory.domain.agent.OmissionReason;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.longterm.LongTermMemory;
import com.davidparry.factory.domain.memory.ReadPriority;
import com.davidparry.factory.domain.memory.SessionView;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.model.ContextBudget;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.TestAgents;

import static org.assertj.core.api.Assertions.assertThat;

class MemoryPackConfigTest {

    private static final AgentId PROBE = new AgentId("probe");

    private static final CandidateSource EXTRA = query -> CandidateOffer.of(List.of(new OfferedCandidate(
            new ContextCandidate("x1", "extra", "Refunds take five days.", ReadPriority.OPTIONAL, 0, 25),
            CandidateTraits.board())));

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(MemoryPackConfig.class)
            .withBean(LongTermMemory.class, TestAgents::longTerm)
            .withBean(ClasspathAgentPackLoader.class, () -> new ClasspathAgentPackLoader(new DefaultResourceLoader()));

    @Test
    void withoutTheSettingAnAttemptKeepsNothingOfItsPack() {
        this.runner.run(context -> {
            MemoryComposer composer = context.getBean(MemoryComposer.class);
            AttemptReport report = AttemptContext.first(new StepKey("probe#1")).report();

            composer.record(report, compose(composer));

            assertThat(report.pack()).isNull();
        });
    }

    @Test
    void withTheSettingAnAttemptNamesItsPacksManifest() {
        this.runner.withPropertyValues(MemoryPackConfig.MANIFESTS + "=true").run(context -> {
            MemoryComposer composer = context.getBean(MemoryComposer.class);
            AttemptReport report = AttemptContext.first(new StepKey("probe#1")).report();
            MemoryPack pack = compose(composer);

            composer.record(report, pack);

            assertThat(report.pack()).isEqualTo(pack.manifest());
        });
    }

    @Test
    void aSourceAModuleAddsAsABeanIsAskedForItsCandidates() {
        this.runner.withBean("extraCandidates", CandidateSource.class, () -> EXTRA)
                .run(context -> assertThat(compose(context.getBean(MemoryComposer.class)).plan().included())
                        .containsExactly("x1"));
    }

    /** A staged block's memory reaches the prompts of the agents the setting names, and only theirs. */
    @Test
    void onlyTheAgentsTheSettingNamesSeeWhatAStagedBlockOffers() {
        this.runner.withBean("stagedCandidates", CandidateSource.class,
                () -> query -> EXTRA.offer(query).withStaged(true))
                .withPropertyValues("factory.memory.v2.compose.agents=readiness").run(context -> {
                    MemoryComposer composer = context.getBean(MemoryComposer.class);

                    assertThat(compose(composer, AgentId.READINESS).plan().included()).containsExactly("x1");
                    assertThat(compose(composer, PROBE).plan().included()).isEmpty();
                    assertThat(compose(composer, PROBE).manifest().omitted())
                            .containsExactly(new Omission("x1", OmissionReason.SHADOW));
                });
    }

    @Test
    void aSettingThatNamesNoAgentPackStopsTheFactory() {
        this.runner.withPropertyValues("factory.memory.v2.compose.agents[0]=readyness")
                .run(context -> assertThat(context).hasFailed().getFailure().rootCause()
                        .hasMessage("factory.memory.v2.compose.agents names 'readyness', which no agent pack defines"));
    }

    private static MemoryPack compose(MemoryComposer composer) {
        return compose(composer, PROBE);
    }

    private static MemoryPack compose(MemoryComposer composer, AgentId agent) {
        AgentSpec<String, String> spec = AgentSpec.of(agent, String.class, String.class)
                .modelRole(ModelRole.DECISION)
                .systemPrompt("You are a probe.")
                .userMessage(input -> input)
                .build();
        InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        MemoryQuery query = new MemoryQuery(spec, "task", new WorkId("w"), 0, List.of(),
                new SessionView(memory, JsonFixtures.codec()), String::length);
        return composer.compose(query, ContextRequest.of(agent, "task", List.of(), ContextBudget.unbounded()),
                new ContextPlanner(String::length, MemorySelector.none()));
    }
}
