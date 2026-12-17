package com.davidparry.factory.adapter.obsidian;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeOutcome;
import com.davidparry.factory.domain.episodic.EpisodeRepository;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

/** {@link ObsidianMemoryAutoConfiguration}: long-term memory and episodes in the vault, each when its part names obsidian. */
class ObsidianMemoryAutoConfigurationTest {

    private final ApplicationContextRunner contexts = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(ObsidianMemoryAutoConfiguration.class));

    @TempDir
    Path vault;

    @Test
    void longTermMemoryOnObsidianIsKeptInTheConfiguredFolderOfTheVault() {
        this.contexts.withPropertyValues("factory.memory.long-term.backend=obsidian",
                "factory.obsidian.vault=" + this.vault, "factory.obsidian.folder=memory/factory")
            .run(context -> {
                assertThat(context).hasSingleBean(ObsidianVaultCheck.class);
                PropositionRepository propositions = context.getBean(PropositionRepository.class);
                assertThat(propositions).isInstanceOf(ObsidianPropositionRepository.class);

                var saved = propositions.save(Proposition.stated(new ContextId("billing"), "qa:currency", "In EUR.",
                        KnowledgeType.SEMANTIC, 0.9, 0.5, 0, false, null, "human:human",
                        Instant.parse("2026-11-25T18:04:05Z")));
                assertThat(this.vault.resolve("memory/factory/billing/" + saved.id() + ".md")).exists();
            });
    }

    @Test
    void episodesOnObsidianAreKeptInTheVaultWithoutLongTermMemory() {
        this.contexts.withPropertyValues("factory.memory.episodes.backend=obsidian",
                "factory.obsidian.vault=" + this.vault)
            .run(context -> {
                assertThat(context).doesNotHaveBean(PropositionRepository.class)
                    .doesNotHaveBean(ObsidianVaultCheck.class);
                EpisodeRepository episodes = context.getBean(EpisodeRepository.class);
                assertThat(episodes).isInstanceOf(ObsidianEpisodeRepository.class);

                Episode episode = new Episode(new MemoryScope("acme", "factory", "Billing", null), AgentId.READINESS, 1,
                        new WorkId("REQ-1"), new StepKey("readiness#1"), 1, 1, EpisodeOutcome.SUCCEEDED, null,
                        List.of(2L), "#1 succeeded", null, List.of(), Instant.parse("2026-12-01T10:00:00Z"));
                assertThat(episodes.record(episode)).isTrue();
                assertThat(this.vault.resolve("factory/_episodes/readiness/" + episode.id() + ".md")).exists();
            });
    }

    @Test
    void withoutAVaultStartupFailsNamingTheSetting() {
        this.contexts.withPropertyValues("factory.memory.long-term.backend=obsidian")
            .run(context -> assertThat(context).hasFailed()
                .getFailure()
                .rootCause()
                .hasMessageContaining("factory.obsidian.vault"));
    }

    @Test
    void otherBackendsLeaveTheModuleOut() {
        this.contexts.run(context -> assertThat(context).hasNotFailed()
            .doesNotHaveBean(ObsidianBackendProperties.class)
            .doesNotHaveBean(PropositionRepository.class)
            .doesNotHaveBean(ObsidianVaultCheck.class)
            .doesNotHaveBean(EpisodeRepository.class));
        this.contexts.withPropertyValues("factory.memory.backend=jdbc", "factory.obsidian.vault=" + this.vault)
            .run(context -> assertThat(context).hasNotFailed().doesNotHaveBean(PropositionRepository.class));
    }
}
