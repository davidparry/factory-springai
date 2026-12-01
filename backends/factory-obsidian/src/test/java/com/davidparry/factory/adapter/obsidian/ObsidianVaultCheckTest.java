package com.davidparry.factory.adapter.obsidian;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.memory.ContextId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

@ExtendWith(OutputCaptureExtension.class)
class ObsidianVaultCheckTest {

    private static final Instant NOW = Instant.parse("2026-11-25T18:04:05Z");

    @TempDir
    Path vault;

    @Test
    void itReportsWhereLongTermMemoryIsKeptAndWhatWasSkipped(CapturedOutput output) throws IOException {
        Path folder = this.vault.resolve("factory");
        ObsidianPropositionRepository repository = new ObsidianPropositionRepository(folder);
        repository.save(stated("billing", "qa:currency"));
        repository.save(stated("billing", "qa:scope"));
        repository.save(stated("search", "qa:engine"));
        Files.writeString(folder.resolve("billing/2.md"), "no properties any more");

        ObsidianPropositionRepository.Survey survey = new ObsidianVaultCheck(repository).check();

        assertThat(survey).isEqualTo(new ObsidianPropositionRepository.Survey(folder.toAbsolutePath(), 2, 3, 1, true));
        assertThat(output).contains("Long-term memory is kept in the Obsidian vault folder " + folder.toAbsolutePath()
                + ": 3 notes in 2 contexts", "Skipped the note 2.md", "Skipped unreadable notes in ")
            .doesNotContain("is not writable");
    }

    @Test
    void anEmptyVaultIsReportedWithoutWarnings(CapturedOutput output) {
        ObsidianPropositionRepository.Survey survey = new ObsidianVaultCheck(
                new ObsidianPropositionRepository(this.vault.resolve("factory"))).check();

        assertThat(survey.notes()).isZero();
        assertThat(output).contains(": 0 notes in 0 contexts").doesNotContain("WARN");
    }

    @Test
    void aFolderTheFactoryCannotWriteToIsReported(CapturedOutput output) throws IOException {
        Path folder = this.vault.resolve("factory");
        ObsidianPropositionRepository repository = new ObsidianPropositionRepository(folder);
        repository.survey();
        assertThat(folder.toFile().setWritable(false)).isTrue();
        try {
            assumeFalse(Files.isWritable(folder), "this user can write to any folder");

            assertThat(new ObsidianVaultCheck(repository).check().writable()).isFalse();
            assertThat(output).contains("is not writable, so long-term memory cannot be saved");
        }
        finally {
            folder.toFile().setWritable(true);
        }
    }

    @Test
    void aVaultThatCannotBeReadIsReportedRatherThanThrown(CapturedOutput output) throws IOException {
        Path file = Files.writeString(this.vault.resolve("a-file"), "not a folder");

        assertThat(new ObsidianVaultCheck(new ObsidianPropositionRepository(file.resolve("factory"))).check()).isNull();
        assertThat(output).contains("Could not read the Obsidian vault folder " + file.resolve("factory"));
    }

    @Test
    void theCheckRunsOffTheStartupThread(CapturedOutput output) {
        ObsidianVaultCheck check = new ObsidianVaultCheck(new ObsidianPropositionRepository(this.vault.resolve("f")));

        check.onApplicationEvent(new ApplicationReadyEvent(new SpringApplication(), new String[0], null, Duration.ZERO));

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(output).contains("0 notes in 0 contexts"));
    }

    private static Proposition stated(String context, String subject) {
        return Proposition.stated(new ContextId(context), subject, "Statement about " + subject,
                KnowledgeType.SEMANTIC, 0.9, 0.5, 0, false, null, "human:human", NOW);
    }
}
