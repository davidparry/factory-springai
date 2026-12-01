package com.davidparry.factory.adapter.obsidian;

import java.nio.file.Path;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextId;

import static org.assertj.core.api.Assertions.assertThat;

/** {@link ObsidianMemoryAutoConfiguration}: long-term memory in the vault only when that part names obsidian. */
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
            .doesNotHaveBean(ObsidianVaultCheck.class));
        this.contexts.withPropertyValues("factory.memory.backend=jdbc", "factory.obsidian.vault=" + this.vault)
            .run(context -> assertThat(context).hasNotFailed().doesNotHaveBean(PropositionRepository.class));
    }
}
