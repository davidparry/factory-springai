package com.davidparry.factory.config;

import java.util.List;
import java.util.function.ToIntFunction;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.adapter.agent.ClasspathAgentPackLoader;
import com.davidparry.factory.adapter.memory.InMemoryEpisodeRepository;
import com.davidparry.factory.domain.agent.AgentContract;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentPack;
import com.davidparry.factory.domain.agent.CandidateSource;
import com.davidparry.factory.domain.agent.ModelRole;
import com.davidparry.factory.domain.episodic.EpisodeCandidates;
import com.davidparry.factory.domain.episodic.EpisodeRecorder;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.run.RunMemory;

import static org.assertj.core.api.Assertions.assertThat;

class EpisodeConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(EpisodeConfig.class)
            .withBean(ClasspathAgentPackLoader.class, () -> new ClasspathAgentPackLoader(new DefaultResourceLoader()));

    @Test
    void episodesAreKeptInThisProcessAndNoneIsRecordedUnlessTheFlagIsSet() {
        this.runner.run(context -> {
            assertThat(context.getBean(MemoryScope.class))
                    .isEqualTo(new MemoryScope("default", "factory", "Application", null));
            assertThat(context.getBean(EpisodeRepository.class)).isInstanceOf(InMemoryEpisodeRepository.class);
            assertThat(context).doesNotHaveBean(RunMemory.class);
            assertThat(context).doesNotHaveBean(CandidateSource.class);
        });
        this.runner.withPropertyValues(EpisodeConfig.EPISODES + "=false")
                .run(context -> assertThat(context).doesNotHaveBean(RunMemory.class));
    }

    @Test
    void withTheFlagSetEachRunsEndIsRecordedUnderTheConfiguredScopeAndItsEpisodesAreOffered() {
        this.runner.withPropertyValues(EpisodeConfig.EPISODES + "=true", "factory.memory.scope.tenant=acme",
                "factory.memory.scope.factory=second", "factory.requirements.project=Billing").run(context -> {
                    assertThat(context.getBean(MemoryScope.class))
                            .isEqualTo(new MemoryScope("acme", "second", "Billing", null));
                    assertThat(context.getBean(RunMemory.class)).isInstanceOf(EpisodeRecorder.class);
                    assertThat(context.getBean(CandidateSource.class)).isInstanceOf(EpisodeCandidates.class);
                });
    }

    @Test
    void episodesKeptByAnotherBackendAreNotKeptInThisProcess() {
        this.runner.withPropertyValues("factory.memory.episodes.backend=jdbc")
                .run(context -> assertThat(context).doesNotHaveBean(EpisodeRepository.class));
    }

    @Test
    void eachAgentIsOnItsPacksContractVersionAndAnAgentWithNoPackOnTheFirst() {
        AgentPack versioned = new AgentPack(AgentId.READINESS, ModelRole.DECISION, "You are the judge.", List.of(),
                List.of(), List.of(), List.of(), null, null, null, null, null, new AgentContract(3, null), null, null);

        ToIntFunction<AgentId> versions = EpisodeConfig.contractVersions(List.of(versioned));

        assertThat(versions.applyAsInt(AgentId.READINESS)).isEqualTo(3);
        assertThat(versions.applyAsInt(AgentId.TRACEABILITY)).isEqualTo(1);
    }
}
