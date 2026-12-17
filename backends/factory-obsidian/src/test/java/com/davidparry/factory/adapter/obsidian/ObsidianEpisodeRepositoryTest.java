package com.davidparry.factory.adapter.obsidian;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeOutcome;
import com.davidparry.factory.domain.episodic.EpisodeQuery;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class ObsidianEpisodeRepositoryTest {

    private static final MemoryScope SCOPE = new MemoryScope("acme", "factory", "Billing", null);

    private static final Instant ENDED = Instant.parse("2026-12-01T10:00:00Z");

    private static final String SECRET = "SECRET_PAYLOAD";

    @TempDir
    Path vault;

    private Path folder;

    private ObsidianEpisodeRepository repository;

    @BeforeEach
    void setUp() {
        this.folder = this.vault.resolve("factory");
        this.repository = new ObsidianEpisodeRepository(this.folder);
    }

    @Test
    void aRecordedEpisodeIsANoteNamedByItsIdInItsAgentsFolder() throws IOException {
        Episode readiness = episode(AgentId.READINESS, 1, ENDED);
        Episode plan = episode(AgentId.DESIGN_TASK_PLAN, 1, ENDED);

        assertThat(this.repository.record(readiness)).isTrue();
        assertThat(this.repository.record(plan)).isTrue();

        Path note = this.folder.resolve("_episodes/readiness/" + readiness.id() + ".md");
        assertThat(ObsidianNotes.readEpisode(Files.readString(note))).isEqualTo(readiness);
        assertThat(note(plan).getParent().getFileName().toString()).matches("design-task-plan-[0-9a-f]{8}");
        assertThat(query(AgentId.DESIGN_TASK_PLAN)).containsExactly(plan);
    }

    @Test
    void anEditMadeInObsidianCountsFromTheNextQuery() throws IOException {
        Episode episode = episode(AgentId.READINESS, 1, ENDED);
        this.repository.record(episode);
        assertThat(query(AgentId.READINESS)).containsExactly(episode);

        Path note = note(episode);
        Files.writeString(note, Files.readString(note).replace("#1 failed", "#1 failed, as a person saw it"));

        assertThat(query(AgentId.READINESS)).extracting(Episode::summary)
                .containsExactly("#1 failed, as a person saw it");
    }

    @Test
    void notesThatMakeNoEpisodeOrAnotherThanTheirNameAreSkippedWithOneWarning(CapturedOutput output)
            throws IOException {
        Episode kept = episode(AgentId.READINESS, 1, ENDED);
        Episode copied = episode(AgentId.READINESS, 2, ENDED.plusSeconds(1));
        this.repository.record(kept);
        Path agent = note(kept).getParent();
        Files.writeString(agent.resolve("broken.md"), SECRET + " with its properties gone\n");
        Files.write(agent.resolve("latin.md"), new byte[] { (byte) 0xC3, (byte) 0x28 });
        Files.writeString(agent.resolve("copy.md"), ObsidianNotes.write(copied));

        assertThat(query(AgentId.READINESS)).containsExactly(kept);
        assertThat(query(AgentId.READINESS)).containsExactly(kept);

        assertThat(output.getOut())
                .contains("Skipped the episode note broken.md in the vault folder 'readiness': it does not start with",
                        "Skipped the episode note latin.md in the vault folder 'readiness': it is not UTF-8 text",
                        "Skipped the episode note copy.md in the vault folder 'readiness': the episode it makes has "
                                + "another id than its name")
                .doesNotContain(SECRET);
        assertThat(output.getOut().split("Skipped the episode note broken.md", -1)).as("warned once while unchanged")
                .hasSize(2);
        assertThat(this.repository.record(copied)).as("a copy is not the episode's own note").isTrue();
        assertThat(query(AgentId.READINESS)).containsExactly(copied, kept);
    }

    @Test
    void aNoteThatNoLongerMakesItsEpisodeStillKeepsItFromBeingRecordedAgain() throws IOException {
        Episode episode = episode(AgentId.READINESS, 1, ENDED);
        this.repository.record(episode);
        Files.writeString(note(episode), "emptied in Obsidian\n");

        assertThat(this.repository.record(episode)).isFalse();
        assertThat(query(AgentId.READINESS)).isEmpty();
    }

    @Test
    void aDeletedNoteIsForgottenAndFreesItsIdWhileOtherAgentsNotesStay() throws IOException {
        Episode first = episode(AgentId.READINESS, 1, ENDED);
        Episode second = episode(AgentId.READINESS, 2, ENDED.plusSeconds(1));
        Episode catalog = episode(AgentId.REQUIREMENTS_CATALOG, 1, ENDED);
        for (Episode episode : List.of(first, second, catalog)) {
            this.repository.record(episode);
        }
        assertThat(query(AgentId.READINESS)).containsExactly(second, first);
        assertThat(query(AgentId.REQUIREMENTS_CATALOG)).containsExactly(catalog);

        Files.delete(note(second));

        assertThat(query(AgentId.READINESS)).containsExactly(first);
        assertThat(query(AgentId.REQUIREMENTS_CATALOG)).containsExactly(catalog);
        assertThat(this.repository.record(second)).isTrue();
    }

    @Test
    void aNoteDeletedWhileItsFolderIsReadIsLeftOut() throws IOException {
        Episode kept = episode(AgentId.READINESS, 1, ENDED);
        Episode doomed = episode(AgentId.READINESS, 2, ENDED);
        this.repository.record(kept);
        this.repository.record(doomed);
        Files.writeString(note(kept).resolveSibling("0-broken.md"), "No properties here.\n");
        Logger logger = (Logger) LoggerFactory.getLogger(ObsidianEpisodeRepository.class);
        AppenderBase<ILoggingEvent> deleting = new AppenderBase<>() {

            @Override
            protected void append(ILoggingEvent event) {
                note(doomed).toFile().delete();
            }
        };
        deleting.start();
        logger.addAppender(deleting);
        try {
            assertThat(query(AgentId.READINESS)).containsExactly(kept);
        }
        finally {
            logger.detachAppender(deleting);
        }
        assertThat(note(doomed)).as("deleted by the warning about the note listed before it").doesNotExist();
    }

    private List<Episode> query(AgentId agent) {
        return this.repository.query(new EpisodeQuery(SCOPE, agent, 1, 10));
    }

    private Path note(Episode episode) {
        return new ObsidianVault(this.folder).episodeFolder(episode.agent()).resolve(episode.id() + ".md");
    }

    private static Episode episode(AgentId agent, int round, Instant ended) {
        return new Episode(SCOPE, agent, 1, new WorkId("REQ-1"), StepKey.of(agent, round), 1, 1,
                EpisodeOutcome.FAILED, "semantic:invalid-output", List.of(2L), "#1 failed", null, List.of(), ended);
    }
}
