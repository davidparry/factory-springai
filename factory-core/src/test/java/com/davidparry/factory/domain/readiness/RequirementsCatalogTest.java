package com.davidparry.factory.domain.readiness;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequirementsCatalogTest {

    private static final WorkId WORK = new WorkId("billing");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final JsonMemoryCodec codec = JsonFixtures.codec();

    @Test
    void aReadyVerdictWithTwoHeadingsIsTwoEntries() {
        write("REQ-1: Empty string returns zero\n"
                + "As a user, I want an empty string to be zero.\n"
                + "AC-1: Given \"\", when add is called, then the result is 0\n"
                + "REQ-2: A single number returns itself\n"
                + "As a user, I want one number to come back unchanged.\n"
                + "Given \"7\", when add is called, then the result is 7",
                List.of("AC-1"));

        RequirementsCatalog catalog = RequirementsCatalog.accepted(board(), "Calculator").orElseThrow().catalog();

        assertThat(catalog.project()).isEqualTo("Calculator");
        assertThat(catalog.requirements()).extracting(RequirementsCatalog.Requirement::id)
                .containsExactly("REQ-001", "REQ-002");
        assertThat(catalog.requirements().getFirst().acceptanceCriteria())
                .containsExactly("Given \"\", when add is called, then the result is 0");
        assertThat(catalog.requirements().get(1).acceptanceCriteria())
                .containsExactly("Given \"7\", when add is called, then the result is 7");
        assertThat(catalog.requirements()).allSatisfy(entry -> {
            assertThat(entry.status()).isEqualTo("pending");
            assertThat(entry.featureFile()).isEqualTo(RequirementsCatalog.FEATURE_FILE);
        });
        assertThat(catalog.toJson()).contains("\"requirements\"").contains("REQ-002");
    }

    @Test
    void oneStoryKeepsEveryCitedCriterionOnOneEntry() {
        write("Must charge in EUR.\nAC-1: the charge is in EUR.\nAC-2: the currency is shown.",
                List.of("AC-1", "AC-2"));

        RequirementsCatalog catalog = RequirementsCatalog.accepted(board(), "Billing").orElseThrow().catalog();

        assertThat(catalog.requirements()).singleElement().satisfies(entry -> {
            assertThat(entry.id()).isEqualTo("REQ-001");
            assertThat(entry.title()).isEqualTo("Must charge in EUR.");
            assertThat(entry.acceptanceCriteria()).containsExactly("the charge is in EUR.", "the currency is shown.");
        });
    }

    @Test
    void aVerdictThatStillNeedsAnAnswerIsNotACatalog() {
        this.memory.append(WORK, this.memory.head(WORK), Producer.agent("readiness"),
                List.of(this.codec.entry(MemoryId.DECISIONS, new ReadinessVerdict(ReadinessStatus.NEEDS_CLARIFICATION,
                        0.4, List.of("the currency"), List.of(), "scripted"))));

        assertThat(RequirementsCatalog.accepted(board(), "Billing")).isEmpty();
    }

    @Test
    void aSecondAcceptanceIsAddedAndADifferentStoryDoesNotReuseAnId() {
        RequirementsCatalog first = boardWith("REQ-1: Charge in EUR\nAC-1: EUR only");
        RequirementsCatalog second = new RequirementsCatalog("Other", "other", List.of(new RequirementsCatalog.Requirement(
                "REQ-001", "Keep invoices", "pending", "Keep them.", List.of("Kept for 90 days."),
                RequirementsCatalog.FEATURE_FILE)));

        RequirementsCatalog merged = first.merge(second);

        assertThat(merged.project()).isEqualTo("Billing");
        assertThat(merged.requirements()).extracting(RequirementsCatalog.Requirement::id)
                .containsExactly("REQ-001", "REQ-002");
        assertThat(merged.requirements().get(1).title()).isEqualTo("Keep invoices");
    }

    @Test
    void theSameTitleReplacesItsEntryAndANewIdIsKept() {
        RequirementsCatalog first = boardWith("REQ-1: Charge in EUR\nAC-1: EUR only");
        RequirementsCatalog second = new RequirementsCatalog("Other", "other", List.of(
                new RequirementsCatalog.Requirement("REQ-001", "Charge in EUR", "pending", "Charge in euros.",
                        List.of("EUR only, and shown."), RequirementsCatalog.FEATURE_FILE),
                new RequirementsCatalog.Requirement("REQ-009", "Export", "pending", "Export it.",
                        List.of("Exported."), RequirementsCatalog.FEATURE_FILE)));

        RequirementsCatalog merged = first.merge(second);

        assertThat(merged.requirements()).extracting(RequirementsCatalog.Requirement::id)
                .containsExactly("REQ-001", "REQ-009");
        assertThat(merged.requirements().getFirst().story()).isEqualTo("Charge in euros.");
        assertThat(merged.requirements().get(1).title()).isEqualTo("Export");
    }

    @Test
    void aBlankBoardAndAVerdictWithNothingToStoreAreNotACatalog() {
        write("", List.of());

        assertThat(RequirementsCatalog.accepted(board(), "Billing")).isEmpty();
    }

    @Test
    void citedCriteriaAloneAreOneEntry() {
        write("", List.of("the charge is in EUR."));

        RequirementsCatalog catalog = RequirementsCatalog.accepted(board(), "Billing").orElseThrow().catalog();

        assertThat(catalog.requirements()).singleElement().satisfies(entry -> {
            assertThat(entry.title()).isEqualTo("the charge is in EUR.");
            assertThat(entry.acceptanceCriteria()).containsExactly("the charge is in EUR.");
        });
        assertThat(catalog.description()).isEqualTo("the charge is in EUR.");
    }

    @Test
    void aTitleOnlyHeadingIsStoredAndARepeatedNumberTakesTheNextId() {
        write("REQ-4: Charge in EUR\nREQ-4: Keep invoices\nAC-1: kept for 90 days.", List.of());

        RequirementsCatalog catalog = RequirementsCatalog.accepted(board(), "Billing").orElseThrow().catalog();

        assertThat(catalog.requirements()).extracting(RequirementsCatalog.Requirement::id)
                .containsExactly("REQ-004", "REQ-001");
        assertThat(catalog.requirements().getFirst().acceptanceCriteria()).containsExactly("Charge in EUR");
        assertThat(catalog.requirements().get(1).title()).isEqualTo("Keep invoices");
    }

    @Test
    void aStoryWithoutCriteriaBecomesTheCriterion() {
        write("Must charge in EUR.\nShow the currency.", List.of());

        RequirementsCatalog catalog = RequirementsCatalog.accepted(board(), "Billing").orElseThrow().catalog();

        assertThat(catalog.requirements()).singleElement().satisfies(entry -> {
            assertThat(entry.title()).isEqualTo("Must charge in EUR.");
            assertThat(entry.acceptanceCriteria()).containsExactly("Must charge in EUR. Show the currency.");
        });
    }

    @Test
    void anUnheadedCriterionIsTitledFromThatCriterion() {
        write("AC-1: the charge is in EUR.", List.of());

        RequirementsCatalog catalog = RequirementsCatalog.accepted(board(), "Billing").orElseThrow().catalog();

        assertThat(catalog.requirements()).singleElement().satisfies(entry -> {
            assertThat(entry.id()).isEqualTo("REQ-001");
            assertThat(entry.title()).isEqualTo("the charge is in EUR.");
        });
    }

    @Test
    void aPreambleWithoutCriteriaIsDroppedAndAnEmptyHeadingIsIgnored() {
        write("See the notes.\n\nAcceptance criteria:\nREQ-1:\nREQ-2: Charge in EUR\nAC-1: EUR only", List.of());

        RequirementsCatalog catalog = RequirementsCatalog.accepted(board(), "Billing").orElseThrow().catalog();

        assertThat(catalog.requirements()).singleElement().satisfies(entry -> {
            assertThat(entry.id()).isEqualTo("REQ-002");
            assertThat(entry.title()).isEqualTo("Charge in EUR");
        });
        assertThat(catalog.requirements()).allSatisfy(entry -> assertThat(entry.story()).doesNotContain("See the notes"));
    }

    @Test
    void aPreambleWithItsOwnCriterionStaysBesideTheHeading() {
        write("AC-1: the notes are kept\nREQ-2: Charge in EUR\nAC-1: EUR only", List.of());

        RequirementsCatalog catalog = RequirementsCatalog.accepted(board(), "Billing").orElseThrow().catalog();

        assertThat(catalog.requirements()).extracting(RequirementsCatalog.Requirement::id)
                .containsExactly("REQ-001", "REQ-002");
        assertThat(catalog.requirements().getFirst().acceptanceCriteria()).containsExactly("the notes are kept");
    }

    @Test
    void aCitationStaysWithTheStoryThatContainsIt() {
        write("REQ-1: Charge\nThe charge is euros.\nREQ-2: Show the currency\nAC-1: the currency is shown.",
                List.of("The charge is euros.", "missing"));

        RequirementsCatalog catalog = RequirementsCatalog.accepted(board(), "Billing").orElseThrow().catalog();

        assertThat(catalog.requirements().getFirst().acceptanceCriteria()).containsExactly("The charge is euros.");
        assertThat(catalog.requirements().get(1).acceptanceCriteria()).containsExactly("the currency is shown.");
    }

    @Test
    void aCitationThatMatchesNeitherStoryUsesTheStory() {
        write("REQ-1: Charge\nThe charge is euros.\nREQ-2: Show the currency\nAC-1: the currency is shown.",
                List.of("missing"));

        RequirementsCatalog catalog = RequirementsCatalog.accepted(board(), "Billing").orElseThrow().catalog();

        assertThat(catalog.requirements().getFirst().acceptanceCriteria()).containsExactly("The charge is euros.");
    }

    @Test
    void aLongTextIsShortenedAndEscapesStayInsideTheJson() {
        write("A".repeat(600) + "\nAC-1: one.\nAC-2: two.", List.of());

        RequirementsCatalog catalog = RequirementsCatalog.accepted(board(), "Billing").orElseThrow().catalog();

        assertThat(catalog.requirements().getFirst().title()).hasSize(120).endsWith("...");
        assertThat(catalog.description()).hasSize(500).endsWith("...");
        assertThat(catalog.toJson()).contains("\"one.\",", "\"two.\"");
    }

    @Test
    void escapesStayInsideTheJson() {
        RequirementsCatalog catalog = new RequirementsCatalog("Billing", "d", List.of(new RequirementsCatalog.Requirement(
                "REQ-001", "Title", "pending", "a\nb\rc\td\\e\"f\u0001", List.of("one.", "two."),
                RequirementsCatalog.FEATURE_FILE)));

        assertThat(catalog.toJson()).contains("\\n", "\\r", "\\t", "\\\\", "\\\"", "\\u0001");
    }

    @Test
    void aMissingFieldIsRefusedAndBlankCriteriaUseTheTitle() {
        assertThat(new RequirementsCatalog(null, null, null)).satisfies(catalog -> {
            assertThat(catalog.project()).isEmpty();
            assertThat(catalog.description()).isEmpty();
            assertThat(catalog.requirements()).isEmpty();
        });
        assertThatThrownBy(() -> new RequirementsCatalog.Requirement(null, "Title", "pending", "story",
                List.of("kept"), RequirementsCatalog.FEATURE_FILE)).isInstanceOf(IllegalArgumentException.class)
                        .hasMessage("A requirement needs a id");
        assertThatThrownBy(() -> new RequirementsCatalog.Requirement("REQ-001", "  ", "pending", "story",
                List.of("kept"), RequirementsCatalog.FEATURE_FILE)).isInstanceOf(IllegalArgumentException.class)
                        .hasMessage("A requirement needs a title");

        RequirementsCatalog.Requirement fromTitle = new RequirementsCatalog.Requirement("REQ-001", "Title", "pending",
                null, null, RequirementsCatalog.FEATURE_FILE);
        RequirementsCatalog.Requirement emptyCriteria = new RequirementsCatalog.Requirement("REQ-001", "Title",
                "pending", "story", List.of(), RequirementsCatalog.FEATURE_FILE);

        assertThat(fromTitle.story()).isEmpty();
        assertThat(fromTitle.acceptanceCriteria()).containsExactly("Title");
        assertThat(emptyCriteria.acceptanceCriteria()).containsExactly("Title");
    }

    private void write(String requirements, List<String> cited) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.human(),
                List.of(this.codec.entry(MemoryId.REQUIREMENTS, requirements)));
        this.memory.append(WORK, this.memory.head(WORK), Producer.agent("readiness"),
                List.of(this.codec.entry(MemoryId.DECISIONS,
                        new ReadinessVerdict(ReadinessStatus.READY, 0.9, List.of(), cited, "scripted"))));
    }

    private RequirementsCatalog boardWith(String requirements) {
        write(requirements, List.of("AC-1"));
        return RequirementsCatalog.accepted(board(), "Billing").orElseThrow().catalog();
    }

    private BoardView board() {
        return new BoardView(this.memory, this.codec, WORK);
    }
}
