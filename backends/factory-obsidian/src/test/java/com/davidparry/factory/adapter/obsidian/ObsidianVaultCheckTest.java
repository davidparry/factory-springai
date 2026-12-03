package com.davidparry.factory.adapter.obsidian;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

@ExtendWith(OutputCaptureExtension.class)
class ObsidianVaultCheckTest {

    private static final Instant NOW = Instant.parse("2026-11-25T18:04:05Z");

    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @TempDir
    Path vault;

    @Test
    void itReportsWhereLongTermMemoryIsKeptAndWhatWasSkipped(CapturedOutput output) throws IOException {
        Path folder = this.vault.resolve("factory");
        ObsidianPropositions propositions = new ObsidianPropositions(folder, null, CLOCK);
        propositions.save(stated("billing", "Invoices are issued in EUR."));
        Proposition broken = propositions.save(stated("billing", "Billing only."));
        propositions.save(stated("search", "Search runs on words."));
        Files.writeString(folder.resolve("billing/" + broken.getId() + ".md"), "no properties any more");

        ObsidianPropositions.Survey survey = new ObsidianVaultCheck(propositions).check();

        assertThat(survey).isEqualTo(new ObsidianPropositions.Survey(folder.toAbsolutePath(), 2, 2, 1, true));
        assertThat(output).contains("Long-term memory is kept in the Obsidian vault folder " + folder.toAbsolutePath()
                + ": 2 notes in 2 contexts", "Skipped the note " + broken.getId() + ".md", "Skipped unreadable notes in ")
            .doesNotContain("is not writable");
    }

    @Test
    void anEmptyVaultIsReportedWithoutWarnings(CapturedOutput output) {
        ObsidianPropositions.Survey survey = new ObsidianVaultCheck(
                new ObsidianPropositions(this.vault.resolve("factory"), null, CLOCK)).check();

        assertThat(survey.notes()).isZero();
        assertThat(output).contains(": 0 notes in 0 contexts").doesNotContain("WARN");
    }

    @Test
    void aFolderTheFactoryCannotWriteToIsReported(CapturedOutput output) throws IOException {
        Path folder = this.vault.resolve("factory");
        ObsidianPropositions propositions = new ObsidianPropositions(folder, null, CLOCK);
        propositions.survey();
        assertThat(folder.toFile().setWritable(false)).isTrue();
        try {
            assumeFalse(Files.isWritable(folder), "this user can write to any folder");

            assertThat(new ObsidianVaultCheck(propositions).check().writable()).isFalse();
            assertThat(output).contains("is not writable, so long-term memory cannot be saved");
        }
        finally {
            folder.toFile().setWritable(true);
        }
    }

    @Test
    void aVaultThatCannotBeReadIsReportedRatherThanThrown(CapturedOutput output) throws IOException {
        Path file = Files.writeString(this.vault.resolve("a-file"), "not a folder");

        assertThat(new ObsidianVaultCheck(new ObsidianPropositions(file.resolve("factory"), null, CLOCK)).check())
            .isNull();
        assertThat(output).contains("Could not read the Obsidian vault folder " + file.resolve("factory"));
    }

    @Test
    void theCheckRunsOffTheStartupThread(CapturedOutput output) {
        ObsidianVaultCheck check = new ObsidianVaultCheck(new ObsidianPropositions(this.vault.resolve("f"), null, CLOCK));

        check.onApplicationEvent(new ApplicationReadyEvent(new SpringApplication(), new String[0], null, Duration.ZERO));

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(output).contains("0 notes in 0 contexts"));
    }

    private static Proposition stated(String context, String text) {
        return Proposition.create(UUID.randomUUID().toString(), context, text, List.of(), 0.9, 0.0, 0.5, null,
                List.of(), NOW, NOW, NOW, PropositionStatus.ACTIVE, 0, List.of(), 0, Map.of(), null, null, List.of(),
                NOW, NOW, false);
    }
}
