package com.davidparry.factory.adapter.obsidian;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.common.ai.model.EmbeddingService;
import com.embabel.common.ai.model.PricingModel;
import com.embabel.common.core.types.SimilarityResult;
import com.embabel.common.core.types.TextSimilaritySearchRequest;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionQuery;
import com.embabel.dice.proposition.PropositionStatus;

import com.davidparry.factory.testsupport.WordEmbeddings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

@ExtendWith(OutputCaptureExtension.class)
class ObsidianPropositionsTest {

    private static final Instant NOW = Instant.parse("2026-11-25T18:04:05Z");

    private static final Instant LATER = NOW.plus(Duration.ofHours(5));

    private static final String SECRET = "SECRET_PAYLOAD";

    @TempDir
    Path vault;

    private Path folder;

    private ObsidianPropositions propositions;

    @BeforeEach
    void setUp() {
        this.folder = this.vault.resolve("factory");
        this.propositions = repository(null);
    }

    @Test
    void aSavedPropositionIsANoteNamedByItsIdInItsContextsFolder() throws IOException {
        Proposition saved = this.propositions.save(proposition("billing", "Invoices are issued in EUR."));
        Proposition odd = this.propositions.save(proposition("product:billing", "In EUR."));

        assertThat(ObsidianNotes.read(Files.readString(note("billing", saved)))).isEqualTo(saved);
        assertThat(this.folder.resolve(ObsidianVault.fileName("product:billing")).resolve(odd.getId() + ".md")).exists();
        assertThat(this.propositions.findById(odd.getId())).isEqualTo(odd);
        assertThat(this.propositions.findByContextIdValue("product:billing")).containsExactly(odd);
        assertThat(this.propositions.count()).isEqualTo(2);
    }

    @Test
    void anEditMadeInObsidianCountsFromTheNextRead() throws IOException {
        Proposition saved = this.propositions.save(proposition("billing", "Invoices are issued in EUR."));
        assertThat(this.propositions.findById(saved.getId())).isEqualTo(saved);
        Path note = note("billing", saved);

        edit(note, "Invoices are issued in EUR.\n", "Invoices are issued in euros, since March.\n");
        edit(note, "factory-pinned: false", "factory-pinned: true");

        Proposition stored = this.propositions.findById(saved.getId());
        assertThat(stored.getText()).isEqualTo("Invoices are issued in euros, since March.");
        assertThat(stored.getPinned()).isTrue();
        assertThat(this.propositions.query(PropositionQuery.againstContext("billing"))).singleElement()
            .satisfies(proposition -> assertThat(proposition.getText()).endsWith("since March."));
    }

    @Test
    void aNoteThatNoLongerMakesAPropositionIsSkippedAndNeverWrittenOver(CapturedOutput output) throws IOException {
        Proposition kept = this.propositions.save(proposition("billing", "Invoices are issued in EUR."));
        Proposition broken = this.propositions.save(proposition("billing", "Billing only."));
        Path brokenNote = note("billing", broken);
        Files.writeString(brokenNote, SECRET + " with its properties gone\n");
        Files.write(this.folder.resolve("billing/not-a-note.md"), new byte[] { (byte) 0xC3, (byte) 0x28, 0x0A });

        assertThat(this.propositions.findByContextIdValue("billing")).containsExactly(kept);
        assertThat(this.propositions.findById(broken.getId())).isNull();
        assertThat(this.propositions.findByContextIdValue("billing")).containsExactly(kept);
        assertThat(output).contains(
                "Skipped the note " + broken.getId() + ".md in the vault folder 'billing': it does not start with",
                "Skipped the note not-a-note.md in the vault folder 'billing': it is not UTF-8 text")
            .doesNotContain(SECRET);
        assertThat(output.getOut().split("Skipped the note " + broken.getId() + ".md", -1)).as("warned once per change")
            .hasSize(2);

        Proposition again = this.propositions.save(broken);

        assertThat(brokenNote).hasContent(SECRET + " with its properties gone\n");
        assertThat(this.folder.resolve("billing/" + broken.getId() + "-2.md")).exists();
        assertThat(this.propositions.findById(broken.getId())).isEqualTo(again);
    }

    @Test
    void aNoteDeletedInObsidianIsGone() throws IOException {
        this.propositions.save(proposition("billing", "One."));
        Proposition deleted = this.propositions.save(proposition("billing", "Two."));

        Files.delete(note("billing", deleted));

        assertThat(this.propositions.findById(deleted.getId())).isNull();
        assertThat(this.propositions.delete(deleted.getId())).isFalse();
        assertThat(this.propositions.findByContextIdValue("billing")).extracting(Proposition::getText)
            .containsExactly("One.");
    }

    @Test
    void deletingAPropositionRemovesItsNoteAndWhatIsKeptBesideIt() throws IOException {
        ObsidianPropositions embedded = repository(new WordEmbeddings());
        Proposition gone = embedded.save(proposition("billing", "A refund reverses the invoice."));
        Proposition kept = embedded.save(proposition("billing", "A login needs a password."));
        embedded.touchAccessed(List.of(gone.getId(), kept.getId()));
        assertThat(entries("embeddings/billing.json")).containsOnlyKeys(gone.getId(), kept.getId());
        assertThat(entries("accessed/billing.json")).containsOnlyKeys(gone.getId(), kept.getId());

        assertThat(embedded.delete(gone.getId())).isTrue();

        assertThat(note("billing", gone)).doesNotExist();
        assertThat(embedded.delete(gone.getId())).isFalse();
        assertThat(entries("embeddings/billing.json")).containsOnlyKeys(kept.getId());
        assertThat(entries("accessed/billing.json")).containsOnlyKeys(kept.getId());
    }

    @Test
    void twoNotesClaimingOneIdLeaveTheOneNamedForItThenTheOneChangedLast(CapturedOutput output) throws IOException {
        Proposition saved = this.propositions.save(proposition("billing", "Invoices are issued in EUR."));
        Path canonical = note("billing", saved);
        Path copy = this.folder.resolve("billing/" + saved.getId() + " copy.md");
        Path older = this.folder.resolve("billing/older.md");
        Files.writeString(copy, Files.readString(canonical).replace("in EUR.", "in USD."));

        assertThat(this.propositions.findById(saved.getId())).isEqualTo(saved);
        assertThat(this.propositions.findByContextIdValue("billing")).containsExactly(saved);
        assertThat(output).contains("Skipped the note " + saved.getId()
                + " copy.md in the vault folder 'billing': another note there already holds proposition " + saved.getId());

        Files.move(canonical, older);
        Files.setLastModifiedTime(older, FileTime.from(NOW.minus(Duration.ofDays(1))));
        Files.setLastModifiedTime(copy, FileTime.from(NOW));

        assertThat(this.propositions.findById(saved.getId()).getText()).isEqualTo("Invoices are issued in USD.");
        assertThat(output).contains("Skipped the note older.md");
        Proposition revised = this.propositions.save(this.propositions.findById(saved.getId())
            .withStatus(PropositionStatus.SUPERSEDED));
        assertThat(ObsidianNotes.read(Files.readString(copy))).isEqualTo(revised);
        assertThat(output.getOut().split("Skipped the note " + saved.getId() + " copy.md", -1)).hasSize(2);
    }

    @Test
    void lastAccessTimesLiveBesideTheNotesAndMayGoMissing(CapturedOutput output) throws IOException {
        Proposition saved = this.propositions.save(proposition("billing", "Invoices are issued in EUR."));
        Path note = note("billing", saved);
        String content = Files.readString(note);

        this.propositions.touchAccessed(List.of(saved.getId(), saved.getId(), "missing"));

        assertThat(note).as("reading never rewrites a note").hasContent(content);
        assertThat(this.propositions.findById(saved.getId()).getLastAccessed()).isEqualTo(LATER);
        assertThat(this.propositions.query(PropositionQuery.againstContext("billing")).getFirst().getLastAccessed())
            .isEqualTo(LATER);
        assertThat(entries("accessed/billing.json")).containsOnlyKeys(saved.getId());

        Path accessed = this.folder.resolve(".factory/accessed/billing.json");
        Files.delete(accessed);
        assertThat(this.propositions.findById(saved.getId()).getLastAccessed()).isEqualTo(saved.getLastAccessed());

        Files.writeString(accessed, "{\"" + saved.getId() + "\": \"not a time\", \"other\": 5}");
        assertThat(this.propositions.findById(saved.getId()).getLastAccessed()).isEqualTo(saved.getLastAccessed());
        assertThat(output).contains("Ignored 2 unreadable entries of the file billing.json beside the notes");

        Files.writeString(accessed, "not json");
        assertThat(this.propositions.findById(saved.getId()).getLastAccessed()).isEqualTo(saved.getLastAccessed());
        assertThat(output).contains("Ignored the unreadable file billing.json beside the notes");

        this.propositions.touchAccessed(List.of(saved.getId()));
        this.propositions.touchAccessed(List.of());
        assertThat(this.propositions.findById(saved.getId()).getLastAccessed()).isEqualTo(LATER);
    }

    @Test
    void savingAgainForgetsWhenThePropositionWasLastRead() {
        Proposition saved = this.propositions.save(proposition("billing", "Invoices are issued in EUR."));
        this.propositions.touchAccessed(List.of(saved.getId()));

        Proposition revised = this.propositions.save(saved.withConfidence(0.5));

        assertThat(this.propositions.findById(saved.getId())).isEqualTo(revised);
    }

    @Test
    void anAccessTimeThatCannotBeWrittenIsLoggedRatherThanThrown(CapturedOutput output) throws IOException {
        Proposition saved = this.propositions.save(proposition("billing", "Invoices are issued in EUR."));
        Path accessed = this.folder.resolve(".factory/accessed");
        Files.delete(accessed);
        Files.writeString(accessed, "a file where the folder should be");

        this.propositions.touchAccessed(List.of(saved.getId()));

        assertThat(output).contains("Could not record when 1 propositions were read in the Obsidian vault folder");
    }

    @Test
    void aPropositionThatChangesContextMovesItsNote() throws IOException {
        ObsidianPropositions embedded = repository(new WordEmbeddings());
        Proposition saved = embedded.save(proposition("billing", "A refund reverses the invoice."));
        embedded.touchAccessed(List.of(saved.getId()));
        Proposition moved = inContext(saved, "search");

        embedded.save(moved);

        assertThat(note("billing", saved)).doesNotExist();
        assertThat(ObsidianNotes.read(Files.readString(note("search", saved)))).isEqualTo(moved);
        assertThat(embedded.findByContextIdValue("billing")).isEmpty();
        assertThat(embedded.findByContextIdValue("search")).containsExactly(moved);
        assertThat(entries("embeddings/billing.json")).isEmpty();
        assertThat(entries("accessed/billing.json")).isEmpty();
        assertThat(entries("embeddings/search.json")).containsOnlyKeys(saved.getId());
    }

    @Test
    void aNoteCountsOnlyInTheFolderOfTheContextItNames(CapturedOutput output) throws IOException {
        Proposition search = proposition("search", "Search runs on words.");
        Files.createDirectories(this.folder.resolve("billing"));
        Files.writeString(this.folder.resolve("billing/" + search.getId() + ".md"), ObsidianNotes.write(search));

        assertThat(this.propositions.findByContextIdValue("billing")).isEmpty();
        assertThat(this.propositions.findByContextIdValue("search")).isEmpty();
        assertThat(this.propositions.findById(search.getId())).isNull();
        assertThat(output).contains("Skipped the note " + search.getId()
                + ".md in the vault folder 'billing': it holds a proposition of a context kept in another folder");
    }

    @Test
    void findsPropositionsByMeaningFromTheEmbeddingsKeptBesideTheNotes() throws IOException {
        Proposition refunds = repository(new WordEmbeddings()).save(proposition("billing", "A refund reverses the invoice."));
        repository(new WordEmbeddings()).save(proposition("billing", "A login needs a password."));
        TextSimilaritySearchRequest request = TextSimilaritySearchRequest.create("refund an invoice", 0.5, 5);
        assertThat(entries("embeddings/billing.json")).hasSize(2);

        Counting restarted = new Counting();
        assertThat(repository(restarted).findSimilarWithScores(request, PropositionQuery.againstContext("billing")))
            .extracting(SimilarityResult::getMatch)
            .containsExactly(refunds);
        assertThat(restarted.texts).as("only the query is embedded").containsExactly("refund an invoice");

        Files.writeString(this.folder.resolve(".factory/embeddings/billing.json"),
                "{\"" + refunds.getId() + "\": \"not base64!\"}");
        Counting repaired = new Counting();
        assertThat(repository(repaired).findSimilarWithScores(request)).extracting(SimilarityResult::getMatch)
            .containsExactly(refunds);
        assertThat(repaired.texts).contains("A refund reverses the invoice.");
    }

    @Test
    void parallelSavesKeepEveryNoteWhole() throws Exception {
        List<String> ids = inParallel(8, 25, (thread, i) -> this.propositions
            .save(proposition("billing", "Statement " + thread + "-" + i)).getId());

        assertThat(ids).hasSize(200).doesNotHaveDuplicates();
        assertThat(this.propositions.findByContextIdValue("billing")).hasSize(200);
    }

    @Test
    void twoRepositoriesShareOneVault() throws Exception {
        ObsidianPropositions other = new ObsidianPropositions(this.vault.resolve("./factory/"), null,
                Clock.fixed(LATER, ZoneOffset.UTC));
        Proposition saved = this.propositions.save(proposition("billing", "Invoices are issued in EUR."));

        assertThat(other.findById(saved.getId())).isEqualTo(saved);
        Proposition superseded = other.save(saved.withStatus(PropositionStatus.SUPERSEDED));
        assertThat(this.propositions.findById(saved.getId())).isEqualTo(superseded);

        List<String> ids = inParallel(4, 20, (thread, i) -> (thread % 2 == 0 ? this.propositions : other)
            .save(proposition("search", "Statement " + thread + "-" + i)).getId());

        assertThat(ids).hasSize(80).doesNotHaveDuplicates();
        assertThat(this.propositions.findByContextIdValue("search")).hasSize(80);
        assertThat(other.findByContextIdValue("search")).hasSize(80);
    }

    @Test
    void filesThatAreNotNotesAreLeftAlone() throws IOException {
        Proposition saved = this.propositions.save(proposition("billing", "Invoices are issued in EUR."));
        Files.createDirectories(this.folder.resolve("billing/attachments.md"));
        Files.writeString(this.folder.resolve("billing/readme.txt"), SECRET);
        Files.writeString(this.folder.resolve("billing/.draft.md"), SECRET);
        Files.writeString(this.folder.resolve("stray.md"), SECRET);
        Files.createDirectories(this.folder.resolve(".obsidian"));

        assertThat(this.propositions.findByContextIdValue("billing")).containsExactly(saved);
        assertThat(this.propositions.survey())
            .isEqualTo(new ObsidianPropositions.Survey(this.folder.toAbsolutePath(), 1, 1, 0, true));
    }

    @Test
    void aContextFolderThatIsAFileFailsTheSaveNamingTheProposition() throws IOException {
        Files.createDirectories(this.folder);
        Files.writeString(this.folder.resolve("billing"), "a file where the folder should be");
        Proposition proposition = proposition("billing", SECRET);

        assertThatIllegalStateException().isThrownBy(() -> this.propositions.save(proposition))
            .withMessage("Proposition '" + proposition.getId()
                    + "' in context 'billing' could not be written (UncheckedIOException)")
            .withCauseInstanceOf(UncheckedIOException.class);
    }

    private ObsidianPropositions repository(EmbeddingService embeddings) {
        return new ObsidianPropositions(this.folder, embeddings, Clock.fixed(LATER, ZoneOffset.UTC));
    }

    private Path note(String context, Proposition proposition) {
        return this.folder.resolve(ObsidianVault.fileName(context)).resolve(proposition.getId() + ".md");
    }

    /** What a file of the factory's own in {@code .factory} holds. */
    private Map<String, Object> entries(String file) throws IOException {
        return JsonMapper.shared().readValue(Files.readString(this.folder.resolve(".factory").resolve(file)),
                new TypeReference<Map<String, Object>>() {
                });
    }

    private static void edit(Path note, String from, String to) throws IOException {
        String content = Files.readString(note);
        assertThat(content).contains(from);
        Files.writeString(note, content.replace(from, to));
    }

    private static List<String> inParallel(int threads, int each, Save save) throws Exception {
        List<Callable<List<String>>> work = new ArrayList<>();
        for (int thread = 0; thread < threads; thread++) {
            int number = thread;
            work.add(() -> {
                List<String> ids = new ArrayList<>();
                for (int i = 0; i < each; i++) {
                    ids.add(save.save(number, i));
                }
                return ids;
            });
        }
        List<String> ids = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            for (Future<List<String>> result : executor.invokeAll(work)) {
                ids.addAll(result.get());
            }
        }
        return ids;
    }

    private static Proposition proposition(String context, String text) {
        return Proposition.create(UUID.randomUUID().toString(), context, text, List.of(), 0.9, 0.0, 0.5,
                "A person answered run W-1", List.of("W-1"), NOW, NOW, NOW, PropositionStatus.ACTIVE, 0, List.of(), 0,
                Map.of(), null, null, List.of(), NOW, NOW, false);
    }

    private static Proposition inContext(Proposition proposition, String context) {
        return Proposition.create(proposition.getId(), context, proposition.getText(), proposition.getMentions(),
                proposition.getConfidence(), proposition.getDecay(), proposition.getImportance(),
                proposition.getReasoning(), proposition.getGrounding(), proposition.getCreated(),
                proposition.getContentRevised(), proposition.getLastAccessed(), proposition.getStatus(),
                proposition.getLevel(), proposition.getSourceIds(), proposition.getReinforceCount(),
                proposition.getMetadata(), proposition.getUri(), proposition.getTemporal(),
                proposition.getProvenanceEntries(), proposition.getContentRevised(), proposition.getMetadataRevised(),
                proposition.getPinned());
    }

    @FunctionalInterface
    private interface Save {

        String save(int thread, int i);
    }

    /** Word embeddings that remember every text they embedded. */
    private static final class Counting implements EmbeddingService {

        private final WordEmbeddings words = new WordEmbeddings();

        private final List<String> texts = new CopyOnWriteArrayList<>();

        @Override
        public float[] embed(String text) {
            this.texts.add(text);
            return this.words.embed(text);
        }

        @Override
        public List<float[]> embed(List<String> texts) {
            return texts.stream().map(this::embed).toList();
        }

        @Override
        public int getDimensions() {
            return this.words.getDimensions();
        }

        @Override
        public String getName() {
            return this.words.getName();
        }

        @Override
        public String getProvider() {
            return this.words.getProvider();
        }

        @Override
        public PricingModel getPricingModel() {
            return this.words.getPricingModel();
        }
    }
}
