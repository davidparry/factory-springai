package com.davidparry.factory.adapter.obsidian;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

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

import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

@ExtendWith(OutputCaptureExtension.class)
class ObsidianPropositionRepositoryTest {

    private static final ContextId BILLING = new ContextId("billing");

    private static final ContextId SEARCH = new ContextId("search");

    private static final Instant NOW = Instant.parse("2026-11-25T18:04:05Z");

    private static final String SECRET = "SECRET_PAYLOAD";

    @TempDir
    Path vault;

    private Path folder;

    private ObsidianPropositionRepository repository;

    @BeforeEach
    void setUp() {
        this.folder = this.vault.resolve("factory");
        this.repository = new ObsidianPropositionRepository(this.folder);
    }

    @Test
    void aSavedPropositionIsANoteNamedByItsIdInItsContextsFolder() throws IOException {
        Proposition saved = this.repository.save(stated(BILLING, "qa:currency", "Invoices are issued in EUR."));
        Proposition odd = this.repository.save(stated(new ContextId("product:billing"), "qa:currency", "In EUR."));

        Path note = this.folder.resolve("billing/" + saved.id() + ".md");
        assertThat(saved.id()).isNotNull();
        assertThat(ObsidianNotes.read(Files.readString(note))).isEqualTo(saved);
        assertThat(this.folder.resolve(ObsidianVault.folderName(odd.context())).resolve(odd.id() + ".md")).exists();
        assertThat(this.repository.findById(odd.id())).contains(odd);
        assertThat(this.repository.query(PropositionQuery.forContext(odd.context()), NOW)).containsExactly(odd);
    }

    @Test
    void anEditMadeInObsidianCountsFromTheNextRead() throws IOException {
        Proposition saved = this.repository.save(stated(BILLING, "qa:currency", "Invoices are issued in EUR."));
        assertThat(this.repository.findById(saved.id())).contains(saved);
        Path note = this.folder.resolve("billing/" + saved.id() + ".md");

        edit(note, "Invoices are issued in EUR.", "Invoices are issued in euros, since March.");
        edit(note, "factory-pinned: false", "factory-pinned: true");

        assertThat(this.repository.findById(saved.id())).hasValueSatisfying(stored -> {
            assertThat(stored.text()).isEqualTo("Invoices are issued in euros, since March.");
            assertThat(stored.pinned()).isTrue();
        });
        assertThat(this.repository.findBySubject(BILLING, "qa:currency")).singleElement()
            .satisfies(stored -> assertThat(stored.text()).endsWith("since March."));
    }

    @Test
    void aNoteThatNoLongerMakesAPropositionIsSkippedWithAWarningThatQuotesNothing(CapturedOutput output)
            throws IOException {
        Proposition kept = this.repository.save(stated(BILLING, "qa:currency", "Invoices are issued in EUR."));
        Proposition broken = this.repository.save(stated(BILLING, "qa:scope", "Billing only."));
        Files.writeString(this.folder.resolve("billing/" + broken.id() + ".md"), SECRET + " with its properties gone\n");
        Path junk = this.folder.resolve("billing/not-a-note.md");
        Files.write(junk, new byte[] { (byte) 0xC3, (byte) 0x28, 0x0A });

        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW)).containsExactly(kept);
        assertThat(this.repository.findById(broken.id())).isEmpty();
        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW)).containsExactly(kept);

        assertThat(output).contains(
                "Skipped the note " + broken.id() + ".md in the vault folder 'billing': it does not start with",
                "Skipped the note not-a-note.md in the vault folder 'billing': it is not UTF-8 text")
            .doesNotContain(SECRET);
        assertThat(output.getOut().split("Skipped the note " + broken.id() + ".md", -1)).as("warned once per change")
            .hasSize(2);
        assertThatIllegalStateException().isThrownBy(() -> this.repository.save(broken))
            .withMessage("Proposition " + broken.id() + " is not stored");
    }

    @Test
    void aDeletedNoteIsGoneAndItsIdIsNotGivenOutAgain() throws IOException {
        this.repository.save(stated(BILLING, "qa:currency", "Invoices are issued in EUR."));
        Proposition deleted = this.repository.save(stated(BILLING, "qa:scope", "Billing only."));
        assertThat(this.repository.findById(deleted.id())).isPresent();

        Files.delete(this.folder.resolve("billing/" + deleted.id() + ".md"));

        assertThat(this.repository.findById(deleted.id())).isEmpty();
        assertThat(this.repository.findBySubject(BILLING, "qa:scope")).isEmpty();
        assertThat(this.repository.save(stated(BILLING, "qa:scope", "Billing and tax.")).id())
            .isNotEqualTo(deleted.id());
    }

    @Test
    void theCounterSurvivesARestartAndDeletions() throws IOException {
        Proposition one = this.repository.save(stated(BILLING, "a", "One."));
        this.repository.save(stated(BILLING, "b", "Two."));
        Proposition three = this.repository.save(stated(SEARCH, "c", "Three."));
        Files.delete(this.folder.resolve("search/" + three.id() + ".md"));

        ObsidianPropositionRepository restarted = new ObsidianPropositionRepository(this.folder);

        assertThat(restarted.save(stated(SEARCH, "d", "Four.")).id()).isNotIn(one.id(), three.id());
        assertThat(restarted.findById(one.id())).isPresent();
    }

    @Test
    void aRestartAssignsAnIdNoNoteAlreadyHas() throws IOException {
        Proposition one = this.repository.save(stated(BILLING, "a", "One."));
        Proposition two = this.repository.save(stated(SEARCH, "b", "Two."));

        assertThat(new ObsidianPropositionRepository(this.folder).save(stated(BILLING, "c", "Three.")).id())
            .isNotIn(one.id(), two.id());
        assertThat(this.repository.save(stated(SEARCH, "e", "Five.")).id()).isNotIn(one.id(), two.id());
    }

    @Test
    void twoNotesClaimingOneIdLeaveTheOneNamedForItThenTheOneChangedLast(CapturedOutput output) throws IOException {
        Proposition saved = this.repository.save(stated(BILLING, "qa:currency", "Invoices are issued in EUR."));
        Path canonical = this.folder.resolve("billing/" + saved.id() + ".md");
        Path copy = this.folder.resolve("billing/" + saved.id() + " copy.md");
        Path older = this.folder.resolve("billing/older.md");
        Files.writeString(copy, Files.readString(canonical).replace("in EUR.", "in USD."));

        assertThat(this.repository.findById(saved.id())).contains(saved);
        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW)).containsExactly(saved);
        assertThat(output).contains(
                "Skipped the note " + saved.id() + " copy.md in the vault folder 'billing': another note there already has factory-id "
                        + saved.id());

        Files.move(canonical, older);
        Files.setLastModifiedTime(older, FileTime.from(NOW.minus(Duration.ofDays(1))));
        Files.setLastModifiedTime(copy, FileTime.from(NOW));

        assertThat(this.repository.findById(saved.id())).hasValueSatisfying(
                stored -> assertThat(stored.text()).isEqualTo("Invoices are issued in USD."));
        assertThat(output).contains("Skipped the note older.md");
        Proposition revised = this.repository.save(this.repository.findById(saved.id()).orElseThrow()
            .withStatus(PropositionStatus.SUPERSEDED));
        assertThat(ObsidianNotes.read(Files.readString(copy))).isEqualTo(revised);
        assertThat(output.getOut().split("Skipped the note " + saved.id() + " copy.md", -1)).hasSize(2);
    }

    @Test
    void lastAccessTimesLiveBesideTheNotesAndMayGoMissing(CapturedOutput output) throws IOException {
        Proposition saved = this.repository.save(stated(BILLING, "qa:currency", "Invoices are issued in EUR."));
        Path notePath = this.folder.resolve("billing/" + saved.id() + ".md");
        String note = Files.readString(notePath);
        Instant later = NOW.plus(Duration.ofHours(5));

        this.repository.touchAccessed(List.of(saved.id(), saved.id(), java.util.UUID.randomUUID()), later);

        assertThat(notePath).as("reading never rewrites a note").hasContent(note);
        assertThat(this.repository.findById(saved.id()).orElseThrow().lastAccessed()).isEqualTo(later);
        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW).getFirst().lastAccessed())
            .isEqualTo(later);

        Path accessed = this.folder.resolve(".factory/accessed/billing.json");
        Files.delete(accessed);
        assertThat(this.repository.findById(saved.id()).orElseThrow().lastAccessed()).isEqualTo(NOW);

        Files.writeString(accessed, "{\"1\": \"not a time\"}");
        assertThat(this.repository.findById(saved.id()).orElseThrow().lastAccessed()).isEqualTo(NOW);
        assertThat(output).contains("Ignored the unreadable access times in billing.json");

        this.repository.touchAccessed(List.of(saved.id()), later);
        assertThat(this.repository.findById(saved.id()).orElseThrow().lastAccessed()).isEqualTo(later);
    }

    @Test
    void aPropositionStaysInItsContext() {
        Proposition saved = this.repository.save(stated(BILLING, "qa:currency", "Invoices are issued in EUR."));
        Proposition moved = new Proposition(saved.id(), SEARCH, saved.subject(), saved.text(), saved.type(),
                saved.confidence(), saved.importance(), saved.decay(), saved.level(), saved.status(), saved.pinned(),
                saved.reinforceCount(), saved.sources(), saved.producer(), saved.created(), saved.revised(),
                saved.lastAccessed(), saved.authority(), saved.validity());

        assertThatIllegalStateException().isThrownBy(() -> this.repository.save(moved))
            .withMessage("Proposition " + saved.id() + " belongs to context 'billing'; it cannot move to 'search'");
    }

    @Test
    void aNoteCountsOnlyInTheFolderOfTheContextItNames() throws IOException {
        Proposition saved = this.repository.save(stated(BILLING, "qa:currency", "Invoices are issued in EUR."));

        edit(this.folder.resolve("billing/" + saved.id() + ".md"), "factory-context: \"billing\"",
                "factory-context: \"search\"");

        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW)).isEmpty();
        assertThat(this.repository.query(PropositionQuery.forContext(SEARCH), NOW)).isEmpty();
    }

    @Test
    void parallelSavesGetUniqueIds() throws Exception {
        List<java.util.UUID> ids = inParallel(8, 25, (thread, i) -> this.repository
            .save(stated(BILLING, "subject-" + thread + "-" + i, "Statement " + i)).id());

        assertThat(ids).hasSize(200).doesNotHaveDuplicates();
    }

    @Test
    void twoRepositoriesShareOneVault() throws Exception {
        ObsidianPropositionRepository other = new ObsidianPropositionRepository(this.vault.resolve("./factory/"));
        Proposition saved = this.repository.save(stated(BILLING, "qa:currency", "Invoices are issued in EUR."));

        assertThat(other.findById(saved.id())).contains(saved);
        assertThatIllegalStateException()
            .isThrownBy(() -> other.save(stated(BILLING, "qa:currency", "Invoices are issued in USD.")));
        other.save(saved.withStatus(PropositionStatus.SUPERSEDED));
        assertThat(this.repository.findById(saved.id()).orElseThrow().status()).isEqualTo(PropositionStatus.SUPERSEDED);

        List<java.util.UUID> ids = inParallel(4, 20, (thread, i) -> (thread % 2 == 0 ? this.repository : other)
            .save(stated(SEARCH, "subject-" + thread + "-" + i, "Statement " + i)).id());

        assertThat(ids).hasSize(80).doesNotHaveDuplicates().doesNotContain(saved.id());
        assertThat(this.repository.query(PropositionQuery.forContext(SEARCH).withLimit(100), NOW)).hasSize(80);
    }

    @Test
    void filesThatAreNotNotesAreLeftAlone() throws IOException {
        Proposition saved = this.repository.save(stated(BILLING, "qa:currency", "Invoices are issued in EUR."));
        Files.createDirectories(this.folder.resolve("billing/attachments.md"));
        Files.writeString(this.folder.resolve("billing/readme.txt"), SECRET);
        Files.writeString(this.folder.resolve("billing/.draft.md"), SECRET);
        Files.writeString(this.folder.resolve("stray.md"), SECRET);
        Files.createDirectories(this.folder.resolve(".obsidian"));

        assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW)).containsExactly(saved);
        assertThat(this.repository.survey()).isEqualTo(
                new ObsidianPropositionRepository.Survey(this.folder.toAbsolutePath(), 1, 1, 0, true));
    }

    @Test
    void aContextFolderThatIsAFileFailsTheSaveNamingTheContext() throws IOException {
        Files.createDirectories(this.folder);
        Files.writeString(this.folder.resolve("billing"), "a file where the folder should be");

        assertThatIllegalStateException()
            .isThrownBy(() -> this.repository.save(stated(BILLING, "qa:currency", SECRET)))
            .withMessage("Proposition in context 'billing' could not be written")
            .withCauseInstanceOf(java.io.UncheckedIOException.class);
    }

    @Test
    void theNoteNamedForItsIdOrElseTheOneChangedLastWinsWhicheverIsListedFirst(CapturedOutput output)
            throws IOException {
        Proposition saved = this.repository.save(stated(BILLING, "qa:currency", "Invoices are issued in EUR."));
        Path canonical = this.folder.resolve("billing/" + saved.id() + ".md");
        Path copy = this.folder.resolve("billing/~copy.md");
        Path moved = this.folder.resolve("billing/~a.md");
        Files.writeString(copy, Files.readString(canonical).replace("in EUR.", "in USD."));
        Files.setLastModifiedTime(copy, FileTime.from(NOW.plus(Duration.ofDays(1))));

        assertThat(this.repository.findById(saved.id())).contains(saved);

        Files.move(canonical, moved);
        Files.setLastModifiedTime(moved, FileTime.from(NOW));
        assertThat(this.repository.query(PropositionQuery.forContext(SEARCH), NOW)).isEmpty();
        assertThat(this.repository.findById(saved.id())).hasValueSatisfying(
                stored -> assertThat(stored.text()).isEqualTo("Invoices are issued in USD."));
        assertThat(output).contains("Skipped the note ~a.md");
        assertThat(output.getOut().split("Skipped the note ~copy.md", -1)).as("warned once while it stays")
            .hasSize(2);

        Files.delete(copy);
        assertThat(this.repository.findById(saved.id())).hasValueSatisfying(
                stored -> assertThat(stored.text()).isEqualTo("Invoices are issued in EUR."));
        Files.writeString(copy, Files.readString(moved).replace("in EUR.", "in USD."));
        Files.setLastModifiedTime(copy, FileTime.from(NOW.minus(Duration.ofDays(1))));
        assertThat(this.repository.findById(saved.id())).hasValueSatisfying(
                stored -> assertThat(stored.text()).isEqualTo("Invoices are issued in EUR."));
        assertThat(output.getOut().split("Skipped the note ~copy.md", -1)).as("warned again once it came back")
            .hasSize(3);
    }

    @Test
    void aNoteDeletedWhileItsFolderIsReadIsLeftOut() throws IOException {
        Proposition kept = this.repository.save(stated(BILLING, "qa:currency", "Invoices are issued in EUR."));
        Path doomed = this.folder.resolve("billing/~doomed.md");
        Files.writeString(this.folder.resolve("billing/0-broken.md"), "No properties here.\n");
        Files.writeString(doomed,
                ObsidianNotes.write(stated(BILLING, "qa:scope", "Billing only.").withId(java.util.UUID.randomUUID())));
        Logger logger = (Logger) LoggerFactory.getLogger(ObsidianPropositionRepository.class);
        AppenderBase<ILoggingEvent> deleting = new AppenderBase<>() {

            @Override
            protected void append(ILoggingEvent event) {
                doomed.toFile().delete();
            }
        };
        deleting.start();
        logger.addAppender(deleting);
        try {
            assertThat(this.repository.query(PropositionQuery.forContext(BILLING), NOW)).containsExactly(kept);
        }
        finally {
            logger.detachAppender(deleting);
        }
        assertThat(doomed).as("deleted by the warning about the note listed before it").doesNotExist();
    }

    private static void edit(Path note, String from, String to) throws IOException {
        String content = Files.readString(note);
        assertThat(content).contains(from);
        Files.writeString(note, content.replace(from, to));
    }

    private static List<java.util.UUID> inParallel(int threads, int each, Save save) throws Exception {
        List<Callable<List<java.util.UUID>>> work = new ArrayList<>();
        for (int thread = 0; thread < threads; thread++) {
            int number = thread;
            work.add(() -> {
                List<java.util.UUID> ids = new ArrayList<>();
                for (int i = 0; i < each; i++) {
                    ids.add(save.save(number, i));
                }
                return ids;
            });
        }
        List<java.util.UUID> ids = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            for (Future<List<java.util.UUID>> result : executor.invokeAll(work)) {
                ids.addAll(result.get());
            }
        }
        return ids;
    }

    private static Proposition stated(ContextId context, String subject, String text) {
        return Proposition.stated(context, subject, text, KnowledgeType.SEMANTIC, 0.9, 0.5, 0, false,
                new SourceRef(new WorkId("W-1"), 1), "human:human", NOW);
    }

    @FunctionalInterface
    private interface Save {

        java.util.UUID save(int thread, int i);
    }
}
