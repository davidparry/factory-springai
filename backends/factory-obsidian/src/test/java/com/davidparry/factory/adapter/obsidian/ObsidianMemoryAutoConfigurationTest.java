package com.davidparry.factory.adapter.obsidian;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionRepository;
import com.embabel.dice.proposition.PropositionStatus;

import com.davidparry.factory.adapter.longterm.LongTermEmbeddings;
import com.davidparry.factory.testsupport.WordEmbeddings;

import static org.assertj.core.api.Assertions.assertThat;

/** {@link ObsidianMemoryAutoConfiguration}: long-term memory in the vault only when that part names obsidian. */
class ObsidianMemoryAutoConfigurationTest {

    private static final Instant NOW = Instant.parse("2026-11-25T18:04:05Z");

    private final ApplicationContextRunner withoutEmbeddings = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(ObsidianMemoryAutoConfiguration.class))
        .withBean(Clock.class, () -> Clock.fixed(NOW, ZoneOffset.UTC));

    private final ApplicationContextRunner contexts = this.withoutEmbeddings
        .withBean(LongTermEmbeddings.class, () -> LongTermEmbeddings.with(new WordEmbeddings()));

    @TempDir
    Path vault;

    @Test
    void longTermMemoryOnObsidianIsKeptInTheConfiguredFolderOfTheVault() {
        this.contexts.withPropertyValues("factory.memory.long-term.backend=obsidian",
                "factory.obsidian.vault=" + this.vault, "factory.obsidian.folder=memory/factory")
            .run(context -> {
                assertThat(context).hasSingleBean(ObsidianVaultCheck.class);
                PropositionRepository propositions = context.getBean(PropositionRepository.class);
                assertThat(propositions).isInstanceOf(ObsidianPropositions.class);
                assertThat(propositions.getSupportsVector()).isTrue();

                Proposition saved = propositions.save(Proposition.create("p-1", "billing", "In EUR.", List.of(), 0.9,
                        0.0, 0.5, null, List.of(), NOW, NOW, NOW, PropositionStatus.ACTIVE, 0, List.of(), 0, Map.of(),
                        null, null, List.of(), NOW, NOW, false));
                assertThat(this.vault.resolve("memory/factory/billing/" + saved.getId() + ".md")).exists();
                assertThat(this.vault.resolve("memory/factory/.factory/embeddings/billing.json")).exists();
            });
    }

    @Test
    void withoutAnEmbeddingModelPropositionsAreFoundByTheirWords() {
        this.withoutEmbeddings.withBean(LongTermEmbeddings.class, LongTermEmbeddings::none)
            .withPropertyValues("factory.memory.long-term.backend=obsidian", "factory.obsidian.vault=" + this.vault)
            .run(context -> assertThat(context.getBean(PropositionRepository.class).getSupportsVector()).isFalse());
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
