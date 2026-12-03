package com.davidparry.factory.adapter.obsidian;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.embabel.dice.proposition.EntityMention;
import com.embabel.dice.proposition.MentionRole;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionStatus;
import com.embabel.dice.temporal.TemporalMetadata;

import com.davidparry.factory.adapter.obsidian.ObsidianNotes.UnreadableNote;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class ObsidianNotesTest {

    private static final Instant CREATED = Instant.parse("2026-11-25T18:04:05.123456789Z");

    private static final Instant REVISED = Instant.parse("2026-11-26T07:00:00.000000001Z");

    private static final String SECRET = "SECRET_PAYLOAD";

    private static final String ID = "3f6c1d2e-0000-4000-8000-00000000002a";

    @Test
    void everyFieldComesBackExactly() {
        Proposition proposition = Proposition.create(ID, "product:billing",
                "Invoices are issued in EUR.\n---\nfactory-id: 7\n\n  indented\ttabbed, Grüße 🚀 日本語\n",
                List.of(new EntityMention("Which currency?", "Question", "qa:which currency?", MentionRole.SUBJECT,
                        Map.of("source", "answer"))),
                0.123456789, 0.25, 0.5, "A person answered run W-17", List.of("W-17", "REQ 2"), CREATED, REVISED,
                REVISED.plusSeconds(60), PropositionStatus.SUPERSEDED, 1, List.of("p-1", "p-2"), 7,
                Map.of("work", "W-17"), "dice://billing/42",
                new TemporalMetadata(CREATED, CREATED, REVISED, null, List.of("p-0"), List.of()), List.of(), REVISED,
                REVISED.plusSeconds(1), true);

        assertThat(ObsidianNotes.read(ObsidianNotes.write(proposition))).isEqualTo(proposition);
    }

    @ParameterizedTest
    @ValueSource(strings = { "true", "null", "0.5", "yes", "~", "- x", ": y", " leading", "trailing ", "#comment",
            "'single'", "\"double\"", "[list]", "{map: 1}", "@at", "`tick`", "%percent", "*alias", "&anchor", "!tag",
            "|", ">", "2026-11-25", "0x1F", "1e3", ".inf", "---", "line one\n---\nline two", "\\back\\slash" })
    void stringsYamlCouldMisreadStayStrings(String value) {
        Proposition proposition = Proposition.create("id " + value, "ctx " + value, value,
                List.of(new EntityMention(value, "Question", "qa:" + value, MentionRole.SUBJECT, Map.of())), 0.9, 0.0,
                0.5, "reasoning " + value, List.of("W " + value), CREATED, REVISED, REVISED,
                PropositionStatus.ACTIVE, 0, List.of(), 0, Map.of("note", value), null, null, List.of(), REVISED,
                REVISED, false);

        assertThat(ObsidianNotes.read(ObsidianNotes.write(proposition))).isEqualTo(proposition);
    }

    @Test
    void theNoteShowsItsPropertiesThenTheStatementAsItsBody() {
        String note = ObsidianNotes.write(proposition("Invoices are issued in EUR."));

        assertThat(note).startsWith("---\n")
            .endsWith("\n---\nInvoices are issued in EUR.\n")
            .contains("factory-id: \"" + ID + "\"\n", "factory-context: \"product:billing\"\n",
                    "factory-status: \"active\"\n", "factory-confidence: 0.9\n", "factory-importance: 0.8\n",
                    "factory-decay: 0.0\n", "factory-level: 0\n", "factory-pinned: false\n",
                    "factory-created: \"2026-11-25T18:04:05.123456789Z\"\n",
                    "factory-revised: \"2026-11-26T07:00:00.000000001Z\"\n", "factory-dice: \"{",
                    "aliases:\n- \"Which currency?\"\n", "tags:\n- \"factory/active\"\n- \"factory/level-0\"\n");
    }

    @Test
    void propertiesEditedInObsidianCountAndTheRestKeepsWhatDiceWrote() {
        Proposition proposition = proposition("Invoices are issued in EUR.");
        String note = ObsidianNotes.write(proposition)
            .replace("factory-status: \"active\"", "factory-status: SUPERSEDED")
            .replace("factory-confidence: 0.9", "factory-confidence: \"0.7\"")
            .replace("factory-importance: 0.8", "factory-importance: 0.25")
            .replace("factory-decay: 0.0", "factory-decay: \" 0.1 \"")
            .replace("factory-pinned: false", "factory-pinned: \"TRUE\"")
            .replace("factory-level: 0", "factory-level: 3")
            .replace("- \"Which currency?\"", "- anything")
            .replace("Invoices are issued in EUR.\n", "Invoices are issued in euros, since March.\n")
            .replace("---\nInvoices", "rating: 5\n---\nInvoices");

        Proposition read = ObsidianNotes.read(note);

        assertThat(read.getText()).isEqualTo("Invoices are issued in euros, since March.");
        assertThat(read.getStatus()).isEqualTo(PropositionStatus.SUPERSEDED);
        assertThat(read.getConfidence()).isEqualTo(0.7);
        assertThat(read.getImportance()).isEqualTo(0.25);
        assertThat(read.getDecay()).isEqualTo(0.1);
        assertThat(read.getPinned()).isTrue();
        assertThat(read.getLevel()).as("only the properties a person may change are read").isZero();
        assertThat(read.getMentions()).isEqualTo(proposition.getMentions());
        assertThat(read.getId()).isEqualTo(ID);
        assertThat(read.getContextIdValue()).isEqualTo("product:billing");
        assertThat(read.getGrounding()).isEqualTo(proposition.getGrounding());
        assertThat(read.getCreated()).isEqualTo(CREATED);
        assertThat(read.getLastAccessed()).isEqualTo(proposition.getLastAccessed());
    }

    @Test
    void propertiesLeftOutKeepWhatDiceWrote() {
        Proposition proposition = proposition("Invoices are issued in EUR.");
        String note = ObsidianNotes.write(proposition)
            .replaceAll("(?m)^factory-(status|confidence|importance|decay|pinned|level|created|revised): .*\n", "");

        assertThat(ObsidianNotes.read(note)).isEqualTo(proposition);
    }

    @Test
    void aByteOrderMarkWindowsLineBreaksAndNoFinalLineBreakAreFine() {
        Proposition proposition = proposition("Invoices are issued in EUR.");
        String note = ObsidianNotes.write(proposition);

        assertThat(ObsidianNotes.read("\uFEFF" + note.replace("\n", "\r\n"))).isEqualTo(proposition);
        assertThat(ObsidianNotes.read(note.substring(0, note.length() - 1))).isEqualTo(proposition);
        assertThat(ObsidianNotes.read(note.replace("\n---\nInvoices", "\n---  \nInvoices"))).isEqualTo(proposition);
    }

    @Test
    void readingAgainLaterKeepsEverythingButTheAccessTime() {
        Proposition proposition = proposition("Invoices are issued in EUR.");
        Instant later = REVISED.plusSeconds(3600);

        Proposition accessed = ObsidianNotes.accessed(proposition, later);

        assertThat(accessed.getLastAccessed()).isEqualTo(later);
        assertThat(ObsidianNotes.accessed(accessed, proposition.getLastAccessed())).isEqualTo(proposition);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', textBlock = """
            SECRET_PAYLOAD without properties                   | it does not start with properties
            ---\\nfactory-id: "p-1"\\nSECRET_PAYLOAD             | no closing --- line
            ---\\nfactory-id: [1\\n---\\nSECRET_PAYLOAD          | not valid YAML
            ---\\n- SECRET_PAYLOAD\\n---\\nbody                  | not a set of names and values
            ---\\n---\\nSECRET_PAYLOAD                           | not a set of names and values
            """)
    void aNoteWithoutPropertiesIsRefused(String note, String reason) {
        refused(note.replace("\\n", "\n"), reason);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', textBlock = """
            factory-dice                                | factory-dice is missing
            factory-dice: [1, 2]                        | factory-dice is not a single value
            factory-dice: SECRET_PAYLOAD                | factory-dice is not a DICE proposition
            factory-dice: '{}'                          | factory-dice is not a DICE proposition
            factory-confidence: high                    | factory-confidence is not a number
            factory-confidence: [0.5]                   | factory-confidence is not a single value
            factory-confidence: 1.5                     | factory-confidence lies in [0, 1], not 1.5
            factory-importance: -0.1                    | factory-importance lies in [0, 1], not -0.1
            factory-decay: NaN                          | factory-decay lies in [0, 1], not NaN
            factory-pinned: maybe                       | factory-pinned is neither true nor false
            factory-status: gone                        | factory-status is not one of [active, superseded, contradicted, promoted, stale, quarantined]
            factory-status: null                        | factory-status is missing
            """)
    void aPropertyThatMakesNoPropositionIsNamedButNotQuoted(String property, String reason) {
        int colon = property.indexOf(':');
        String name = colon < 0 ? property : property.substring(0, colon);
        String note = ObsidianNotes.write(proposition(SECRET))
            .replaceFirst("(?m)^" + name + ": .*\n", colon < 0 ? "" : property.replace("\\", "\\\\").replace("$", "\\$") + "\n");

        refused(note, reason);
    }

    @Test
    void aPropositionDiceWouldNotMakeIsRefused() {
        String note = ObsidianNotes.write(proposition(SECRET));
        assertThat(note).contains("\\\"confidence\\\":0.9");

        refused(note.replace("\\\"confidence\\\":0.9", "\\\"confidence\\\":7.0"), "factory-dice is not a DICE proposition");
    }

    @Test
    void aNoteWithoutAStatementIsRefused() {
        String note = ObsidianNotes.write(proposition("Invoices are issued in EUR."));

        refused(note.replace("Invoices are issued in EUR.\n", ""), "it has no statement");
        refused(note.replace("Invoices are issued in EUR.\n", " \n"), "it has no statement");
    }

    private static void refused(String note, String reason) {
        assertThatExceptionOfType(UnreadableNote.class).isThrownBy(() -> ObsidianNotes.read(note))
            .withMessageContaining(reason)
            .withMessageNotContaining(SECRET);
    }

    private static Proposition proposition(String text) {
        return Proposition.create(ID, "product:billing", text,
                List.of(new EntityMention("Which currency?", "Question", "qa:which currency?", MentionRole.SUBJECT,
                        Map.of())),
                0.9, 0.0, 0.8, "A person answered run W-17", List.of("W-17"), CREATED, REVISED, REVISED,
                PropositionStatus.ACTIVE, 0, List.of(), 0, Map.of(), null, null, List.of(), REVISED, REVISED, false);
    }
}
