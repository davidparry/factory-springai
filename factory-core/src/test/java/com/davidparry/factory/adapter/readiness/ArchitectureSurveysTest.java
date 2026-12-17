package com.davidparry.factory.adapter.readiness;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryContextLocks;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.domain.longterm.GateAdmissionPolicy;
import com.davidparry.factory.domain.longterm.MemoryAdmissionService;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ArchitectureLayout;
import com.davidparry.factory.domain.readiness.ArchitectureRecord;
import com.davidparry.factory.domain.readiness.RepositoryUrls.Found;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class ArchitectureSurveysTest {

    private static final String URL = "https://github.com/acme/widget";

    private static final String OTHER = "https://github.com/acme/other";

    private static final WorkId WORK = new WorkId("survey-work");

    private final InMemoryMemoryStore store = new InMemoryMemoryStore(Clock.systemUTC());

    private final InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();

    private final ArchitectureMemory memory = new ArchitectureMemory(this.propositions,
            new MemoryAdmissionService(this.propositions, new GateAdmissionPolicy(LongTermSettings.defaults()), new InMemoryContextLocks()),
            Clock.fixed(Instant.parse("2026-12-11T12:00:00Z"), ZoneOffset.UTC));

    @Test
    void nothingCheckedOutStoresTheNarrativeAndSkipsTheModelInput() {
        Path sandbox = Path.of("target/missing-sandbox");
        ArchitectureSurveys surveys = new ArchitectureSurveys(null);
        BoardView board = board();

        assertThat(surveys.surveyed("", List.of(found(URL, "widget")), null, WORK.value())).isEmpty();
        assertThat(surveys.input(null, sandbox, WORK.value())).isEmpty();
        assertThat(surveys.accept(board, "CL:9", List.of(), sandbox, null, null).narrative()).isEmpty();
        assertThat(surveys.accept(board, "CL:9", List.of(), sandbox, WORK.value(), "  kept  ").narrative()).isEqualTo("  kept  ");
        assertThat(surveys.area(board, sandbox.resolve("missing"), URL, "root")).contains("not checked out");
        assertThat(surveys.area(board, null, URL, "root")).contains("not checked out");
    }

    @Test
    void aMatchingFingerprintIsReusedAndAChangedCheckoutIsNot() throws Exception {
        Path sandbox = Files.createTempDirectory("architecture-surveys");
        Path checkout = sandbox.resolve(WORK.value()).resolve("widget");
        Files.createDirectories(checkout);
        Files.writeString(checkout.resolve("Bill.java"), "public record Bill(String id) {}");
        Files.writeString(checkout.resolve("README.md"), "A shop.");
        ArchitectureSurveys surveys = new ArchitectureSurveys(this.memory);
        BoardView board = board();
        Found widget = found(URL, "widget");

        assertThat(surveys.surveyed("CL:9", List.of(widget), sandbox, WORK.value())).isEmpty();
        String input = surveys.input(List.of(widget), sandbox, WORK.value()).orElseThrow();
        assertThat(input).contains("Repository: " + URL).contains("Commit: none").contains("root").contains("Readme:")
                .contains("A shop.");
        assertThat(surveys.area(board, checkout, URL, "missing")).contains("There is no area missing").contains("root");
        String first = surveys.area(board, checkout, URL, "root");
        assertThat(first).contains("Bill");
        assertThat(surveys.area(board, checkout, URL, "root")).isEqualTo(first);

        Files.writeString(checkout.resolve("Bill.java"), "public record Invoice(String id) {}");
        assertThat(surveys.area(board, checkout, URL, "root")).contains("Invoice");

        Files.writeString(checkout.resolve("Bill.java"), "public record Bill(String id) {}");
        assertThat(surveys.area(board, checkout, URL, "root")).contains("Bill");
        this.memory.recall(board, URL, "root", "stale-hash", "stale");

        surveys.accept(board, "CL:9", List.of(widget), sandbox, WORK.value(), null);
        assertThat(this.memory.active(URL).orElseThrow().narrative()).isEmpty();
        var accepted = surveys.accept(board, "CL:9", List.of(widget), sandbox, WORK.value(), "  a modular monolith  ");
        assertThat(accepted.narrative()).contains("a modular monolith").contains("client: CL:9").contains(URL);
        ArchitectureRecord record = this.memory.active(URL).orElseThrow();
        assertThat(record.narrative()).isEqualTo("a modular monolith");
        assertThat(record.understandingHash())
                .isEqualTo(ArchitectureLayout.understanding("a modular monolith", List.of()));
        assertThat(surveys.surveyed("CL:9", List.of(widget), sandbox, WORK.value()).orElseThrow().narrative())
                .contains("a modular monolith");

        Files.writeString(checkout.resolve("Extra.java"), "public record Extra(String id) {}");
        assertThat(surveys.surveyed("CL:9", List.of(widget), sandbox, WORK.value())).isEmpty();
    }

    @Test
    void aSecondRepositoryIsSeparatedAndALongIndexIsCut() throws Exception {
        Path sandbox = Files.createTempDirectory("architecture-surveys-long");
        Path widget = sandbox.resolve(WORK.value()).resolve("widget");
        Path other = sandbox.resolve(WORK.value()).resolve("other");
        Files.createDirectories(widget);
        Files.createDirectories(other);
        Files.writeString(widget.resolve("Bill.java"), "public record Bill(String id) {}");
        Files.writeString(widget.resolve("README.md"), "R".repeat(20_000));
        Files.writeString(other.resolve("Item.java"), "public record Item(String id) {}");
        ArchitectureSurveys surveys = new ArchitectureSurveys(this.memory);

        String input = surveys.input(List.of(found(URL, "widget"), found(OTHER, "other"), found(URL, "absent")), sandbox,
                WORK.value()).orElseThrow();
        assertThat(input).contains("Readme:").contains("Repository: " + OTHER).contains("\n\nRepository:");
        assertThat(input).doesNotContain("R".repeat(20_000));

        Path wide = sandbox.resolve(WORK.value()).resolve("wide");
        StringBuilder pom = new StringBuilder("<modules>\n");
        for (int index = 0; index < 160; index++) {
            String id = String.format("m%03d", index);
            Files.createDirectories(wide.resolve(id));
            Files.writeString(wide.resolve(id).resolve("pom.xml"), "<project/>");
            pom.append("<module>").append(id).append("</module>\n");
        }
        Files.writeString(wide.resolve("pom.xml"), pom.append("</modules>").toString());
        String cut = surveys.input(List.of(found("https://github.com/acme/wide", "wide")), sandbox, WORK.value()).orElseThrow();
        assertThat(cut).contains("Further areas are stored and can be read one at a time.").contains("m000");
        assertThat(cut).doesNotContain("m159");
        assertThat(surveys.area(board(), wide, "https://github.com/acme/wide", "m000")).doesNotContain("There is no area");

        surveys.accept(board(), "CL:1", List.of(found(URL, "widget")), sandbox, WORK.value(), "a shop");
        surveys.accept(board(), "", List.of(found(OTHER, "other")), sandbox, WORK.value(), "items");
        Files.writeString(other.resolve("Extra.java"), "public record Extra(String id) {}");
        assertThat(surveys.surveyed("", List.of(found(URL, "widget"), found(OTHER, "other")), sandbox, WORK.value())).isEmpty();
    }

    @Test
    void aReadmeIsLeftOutOnceTheIndexHasFilledItsLimit() throws Exception {
        String url = "https://ex.test/r";
        int count = 1;
        String fitted = null;
        for (; count < 200; count++) {
            String input = index(url, count, 0, 1, false);
            if (input.contains("Further areas")) {
                break;
            }
            fitted = input;
        }
        int modules = count - 1;
        int gap = 12_000 - (fitted.length() + 1);
        int extra = gap / 2;
        int files = gap % 2 == 0 ? 1 : 10;
        if (files == 10) {
            extra = (gap - 1) / 2;
        }
        String full = index(url, modules, extra, files, true);

        assertThat(full).doesNotContain("README-SENTINEL").doesNotContain("Further areas");
    }

    private static String index(String url, int modules, int extra, int lastFiles, boolean readme) throws Exception {
        Path sandbox = Files.createTempDirectory("architecture-full");
        Path checkout = sandbox.resolve("full").resolve("r");
        StringBuilder pom = new StringBuilder("<modules>\n");
        for (int index = 0; index < modules; index++) {
            String id = String.format("m%03d", index);
            if (index == modules - 1) {
                id = id + "x".repeat(extra);
            }
            int files = index == modules - 1 ? lastFiles : 1;
            for (int file = 0; file < files; file++) {
                Path source = checkout.resolve(id).resolve("F" + file + ".java");
                Files.createDirectories(source.getParent());
                Files.writeString(source, "class F" + file + " {}");
            }
            pom.append("<module>").append(id).append("</module>\n");
        }
        Files.writeString(checkout.resolve("pom.xml"), pom.append("</modules>").toString());
        if (readme) {
            Files.writeString(checkout.resolve("README.md"), "README-SENTINEL");
        }
        return new ArchitectureSurveys(null).input(List.of(new Found(url, "r")), sandbox, "full").orElseThrow();
    }

    private BoardView board() {
        this.store.append(WORK, this.store.head(WORK), Producer.source("requirements-fetcher"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", "Must do X.")));
        return new BoardView(this.store, JsonFixtures.codec(), WORK);
    }

    private static Found found(String url, String name) {
        return new Found(url, name);
    }
}
