package com.davidparry.factory.adapter.obsidian;

import java.time.Instant;
import java.util.UUID;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.davidparry.factory.adapter.obsidian.ObsidianNotes.UnreadableNote;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.episodic.Episode;
import com.davidparry.factory.domain.episodic.EpisodeOutcome;
import com.davidparry.factory.domain.longterm.Authority;
import com.davidparry.factory.domain.longterm.KnowledgeType;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.longterm.SourceRef;
import com.davidparry.factory.domain.longterm.Validity;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.WorkId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class ObsidianNotesTest {

    private static final Instant CREATED = Instant.parse("2026-11-25T18:04:05.123456789Z");

    private static final Instant REVISED = Instant.parse("2026-11-26T07:00:00.000000001Z");

    private static final String SECRET = "SECRET_PAYLOAD";

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-00000000002a");

    @Test
    void everyFieldComesBackExactly() {
        Proposition proposition = new Proposition(ID, new ContextId("product:billing"), "qa:currency",
                "Invoices are issued in EUR.\n---\nfactory-id: 7\n\n  indented\ttabbed, Grüße 🚀 日本語\n",
                KnowledgeType.PROCEDURAL, 0.123456789, 0.5, 0.25, 3, PropositionStatus.SUPERSEDED, true, 7,
                List.of(new SourceRef(new WorkId("W-17#draft"), 3), new SourceRef(new WorkId("REQ 2"), 9, "intake")),
                "llm:design", CREATED, REVISED, null, Authority.APPROVED_POLICY, new Validity(CREATED, REVISED));

        assertThat(ObsidianNotes.read(ObsidianNotes.write(proposition))).isEqualTo(proposition);
    }

    @ParameterizedTest
    @ValueSource(strings = { "true", "null", "0.5", "yes", "~", "- x", ": y", " leading", "trailing ", "#comment",
            "'single'", "\"double\"", "[list]", "{map: 1}", "@at", "`tick`", "%percent", "*alias", "&anchor", "!tag",
            "|", ">", "2026-11-25", "0x1F", "1e3", ".inf", "---", "line one\n---\nline two", "\\back\\slash" })
    void stringsYamlCouldMisreadStayStrings(String value) {
        Proposition proposition = new Proposition(ID, new ContextId("ctx " + value), value, value,
                KnowledgeType.SEMANTIC, 0.9, 0.5, 0, 0, PropositionStatus.ACTIVE, false, 0,
                List.of(new SourceRef(new WorkId("W " + value), 1, "group " + value)), "producer " + value, CREATED,
                REVISED, null, null, null);

        assertThat(ObsidianNotes.read(ObsidianNotes.write(proposition))).isEqualTo(proposition);
    }

    @Test
    void theNoteShowsTheAuthorityWhenItHeldAndOnlyTheOriginGroupsThatAreNotTheSourceItself() {
        Proposition proposition = new Proposition(ID, new ContextId("product:billing"), "qa:currency", "EUR.",
                KnowledgeType.SEMANTIC, 0.9, 0.5, 0, 0, PropositionStatus.ACTIVE, false, 0,
                List.of(new SourceRef(new WorkId("W-17"), 3), new SourceRef(new WorkId("W-18"), 2, "agent:judge on W-18")),
                "agent:judge", CREATED, REVISED, null, null, null);

        assertThat(ObsidianNotes.write(proposition))
                .contains("factory-authority: \"agent_observation\"\n",
                        "factory-valid-from: \"2026-11-25T18:04:05.123456789Z\"\n",
                        "factory-origins:\n  W-18#2: \"agent:judge on W-18\"\n")
                .doesNotContain("factory-valid-to", "W-17#3:");
        assertThat(ObsidianNotes.write(proposition.withSources(List.of(new SourceRef(new WorkId("W-17"), 3)))))
                .doesNotContain("factory-origins");
    }

    @Test
    void aNoteWrittenBeforeAuthorityAndValidityTakesItsProducersAndHoldsSinceItWasCreated() {
        Proposition read = ObsidianNotes.read(note("factory-sources", "factory-sources: [W-17#3, W-18#2]\n"
                + "factory-origins: {\"W-18#2\": intake, \"W-99#1\": unused}"));

        assertThat(read.authority()).isEqualTo(Authority.HUMAN_ANSWER);
        assertThat(read.validity()).isEqualTo(Validity.since(Instant.parse("2026-11-25T18:04:05Z")));
        assertThat(read.sources()).extracting(SourceRef::originGroup).containsExactly("W-17#3", "intake");
        assertThat(ObsidianNotes.read(note("factory-sources", "factory-sources: W-18#2\nfactory-origins: null"))
                .sources()).containsExactly(new SourceRef(new WorkId("W-18"), 2));
        assertThat(ObsidianNotes.read(note("factory-authority", "factory-authority: Approved_Policy\n"
                + "factory-valid-from: 2026-11-26\nfactory-valid-to: \"2026-11-27T00:00:00Z\"")))
                .satisfies(edited -> {
                    assertThat(edited.authority()).isEqualTo(Authority.APPROVED_POLICY);
                    assertThat(edited.validity()).isEqualTo(new Validity(Instant.parse("2026-11-26T00:00:00Z"),
                            Instant.parse("2026-11-27T00:00:00Z")));
                });
    }

    @Test
    void theNoteShowsItsPropertiesThenTheStatementAsItsBody() {
        Proposition proposition = proposition(ID, "Invoices are issued in EUR.");

        String note = ObsidianNotes.write(proposition);

        assertThat(note).startsWith("---\n").endsWith("\n---\nInvoices are issued in EUR.\n")
            .contains("factory-id: \"" + ID + "\"\n", "factory-context: \"product:billing\"\n", "factory-type: \"semantic\"\n",
                    "factory-created: \"2026-11-25T18:04:05.123456789Z\"\n", "- \"W-17#3\"\n",
                    "aliases:\n- \"qa:currency\"\n", "tags:\n- \"factory/semantic\"\n- \"factory/active\"\n");
    }

    @Test
    void propertiesObsidianRewroteAreStillRead() {
        String note = """
                ---
                factory-id: "00000000-0000-0000-0000-00000000002a"
                factory-context: product:billing
                factory-subject: qa:currency
                factory-type: Semantic
                factory-status: ACTIVE
                factory-confidence: "0.9"
                factory-importance: 0.5
                factory-decay: 0
                factory-level: " 1 "
                factory-pinned: "TRUE"
                factory-reinforced: 2
                factory-producer: human:human
                factory-created: 2026-11-25T18:04
                factory-revised: 2026-11-26
                factory-sources: W-17#3
                aliases: [anything]
                tags: [factory/whatever]
                rating: 5
                ---
                Invoices are issued in EUR.
                """;

        Proposition read = ObsidianNotes.read(note);

        assertThat(read.id()).isEqualTo(ID);
        assertThat(read.context()).isEqualTo(new ContextId("product:billing"));
        assertThat(read.type()).isEqualTo(KnowledgeType.SEMANTIC);
        assertThat(read.status()).isEqualTo(PropositionStatus.ACTIVE);
        assertThat(read.confidence()).isEqualTo(0.9);
        assertThat(read.decay()).isZero();
        assertThat(read.level()).isEqualTo(1);
        assertThat(read.pinned()).isTrue();
        assertThat(read.reinforceCount()).isEqualTo(2);
        assertThat(read.created()).isEqualTo(Instant.parse("2026-11-25T18:04:00Z"));
        assertThat(read.revised()).isEqualTo(Instant.parse("2026-11-26T00:00:00Z"));
        assertThat(read.lastAccessed()).isEqualTo(read.revised());
        assertThat(read.sources()).containsExactly(new SourceRef(new WorkId("W-17"), 3));
        assertThat(read.text()).isEqualTo("Invoices are issued in EUR.");
        assertThat(ObsidianNotes.read(note("factory-pinned", "factory-pinned: \" False \"")).pinned()).isFalse();
    }

    @Test
    void aByteOrderMarkWindowsLineBreaksAndNoSourcesAreFine() {
        String note = "\uFEFF---\r\n" + properties("").replace("\n", "\r\n") + "---  \r\nNo final line break";

        Proposition read = ObsidianNotes.read(note);

        assertThat(read.sources()).isEmpty();
        assertThat(read.text()).isEqualTo("No final line break");
        assertThat(ObsidianNotes.read(note("factory-sources", "factory-sources: null")).sources()).isEmpty();
        assertThat(ObsidianNotes.read(note("factory-pinned", "factory-pinned: false")).pinned()).isFalse();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', textBlock = """
            SECRET_PAYLOAD without properties                   | it does not start with properties
            ---\\nfactory-id: "00000000-0000-0000-0000-000000000001"\\nSECRET_PAYLOAD                | no closing --- line
            ---\\nfactory-id: [1\\n---\\nSECRET_PAYLOAD          | not valid YAML
            ---\\n- SECRET_PAYLOAD\\n---\\nbody                  | not a set of names and values
            ---\\n---\\nSECRET_PAYLOAD                           | not a set of names and values
            """)
    void aNoteWithoutPropertiesIsRefused(String note, String reason) {
        refused(note.replace("\\n", "\n"), reason);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', textBlock = """
            factory-id                                  | factory-id is missing
            factory-id: [1, 2]                          | factory-id is not a single value
            factory-id: abc                             | factory-id is not a GUID
            factory-confidence: high                    | factory-confidence is not a number
            factory-confidence: 1.5                     | confidence lies in [0, 1]
            factory-pinned: maybe                       | factory-pinned is neither true nor false
            factory-type: fact                          | factory-type is not one of [semantic, episodic, procedural, working]
            factory-status: gone                        | factory-status is not one of
            factory-created: yesterday                  | factory-created is not a date and time
            factory-sources: {work: W-17}               | factory-sources is not a list
            factory-sources: ['#3']                     | factory-sources holds an entry that is not work#sequence
            factory-sources: [W-17]                     | factory-sources holds an entry that is not work#sequence
            factory-sources: [W-17#three]               | factory-sources holds an entry that is not work#sequence
            factory-sources: [W-17#0]                   | Board sequences start at 1
            factory-origins: [intake]                   | factory-origins is not a set of names and values
            factory-origins: {W-17#3: [a, b]}           | factory-origins holds a group that is not a single value
            factory-authority: boss                     | factory-authority is not one of [inference, agent_observation
            factory-valid-to: "2000-01-01T00:00:00Z"    | A proposition cannot stop holding before it starts
            factory-valid-from: someday                 | factory-valid-from is not a date and time
            factory-level: 99999999999                  | a count in its properties is too large
            factory-level: high                         | factory-level is not a whole number
            factory-subject: null                       | factory-subject is missing
            factory-context: ' '                        | A memory context needs an id
            """)
    void aPropertyThatMakesNoPropositionIsNamedButNotQuoted(String property, String reason) {
        int colon = property.indexOf(':');

        refused(note(colon < 0 ? property : property.substring(0, colon), colon < 0 ? "" : property)
            .replace("Invoices are issued in EUR.", SECRET), reason);
    }

    @Test
    void aNoteWithoutAStatementIsRefused() {
        refused(note("factory-id", "factory-id: \"00000000-0000-0000-0000-000000000001\"").replace("Invoices are issued in EUR.\n", ""),
                "A proposition needs a text");
    }

    @Test
    void anEpisodeComesBackExactlyWithItsSummaryAsTheBody() {
        Episode episode = episode("billing-api", "semantic:invalid-output", "Ask which currency first.");

        String note = ObsidianNotes.write(episode);

        assertThat(note).startsWith("---\n").endsWith("\n---\n#1 failed on invalid output; #2 succeeded\n")
                .contains("factory-agent: \"readiness\"\n", "factory-contract-version: 3\n",
                        "factory-step: \"readiness#2\"\n", "factory-outcome: \"failed\"\n", "factory-evidence:\n- 2\n- 5\n",
                        "factory-lesson: \"Ask which currency first.\"\n", "factory-contexts:\n- \"product:billing\"\n",
                        "tags:\n- \"factory/episode\"\n- \"factory/failed\"\n");
        assertThat(ObsidianNotes.readEpisode(note)).isEqualTo(episode);
        Episode bare = episode(null, null, null);
        assertThat(ObsidianNotes.write(bare)).doesNotContain(ObsidianNotes.REPOSITORY, ObsidianNotes.FAILURE_CLASS,
                ObsidianNotes.LESSON);
        assertThat(ObsidianNotes.readEpisode(ObsidianNotes.write(bare))).isEqualTo(bare);
    }

    @Test
    void episodePropertiesObsidianRewroteAreStillRead() {
        String note = """
                ---
                factory-tenant: acme
                factory-factory: factory
                factory-project: Billing
                factory-agent: readiness
                factory-contract-version: "3"
                factory-work: REQ-1
                factory-step: readiness#2
                factory-first-attempt: 1
                factory-last-attempt: " 2 "
                factory-outcome: Succeeded
                factory-evidence: "7"
                factory-contexts: product:billing
                factory-ended: 2026-12-01T10:00
                tags: [factory/whatever]
                ---
                #2 succeeded
                """;

        Episode read = ObsidianNotes.readEpisode(note);

        assertThat(read.scope()).isEqualTo(new MemoryScope("acme", "factory", "Billing", null));
        assertThat(read.contractVersion()).isEqualTo(3);
        assertThat(read.lastAttempt()).isEqualTo(2);
        assertThat(read.outcome()).isEqualTo(EpisodeOutcome.SUCCEEDED);
        assertThat(read.evidence()).containsExactly(7L);
        assertThat(read.contexts()).containsExactly(new ContextId("product:billing"));
        assertThat(read.endedAt()).isEqualTo(Instant.parse("2026-12-01T10:00:00Z"));
        assertThat(read.summary()).isEqualTo("#2 succeeded");
        assertThat(ObsidianNotes.readEpisode(note.replace("factory-evidence: \"7\"\n", "")
                .replace("factory-contexts: product:billing", "factory-contexts: null"))).satisfies(lists -> {
                    assertThat(lists.evidence()).isEmpty();
                    assertThat(lists.contexts()).isEmpty();
                });
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', textBlock = """
            factory-tenant                              | factory-tenant is missing
            factory-repository: [a, b]                  | factory-repository is not a single value
            factory-agent: ' '                          | An agent needs an id
            factory-contract-version: 0                 | A contract version starts at 1, not 0
            factory-contract-version: 99999999999       | a count in its properties is too large
            factory-first-attempt: first                | factory-first-attempt is not a whole number
            factory-last-attempt: 0                     | An episode's attempts run upwards from 1, not from 1 to 0
            factory-outcome: maybe                      | factory-outcome is not one of [succeeded, failed
            factory-evidence: {first: 2}                | factory-evidence is not a list
            factory-evidence: [[2]]                     | factory-evidence holds an item that is not a single value
            factory-evidence: [two]                     | factory-evidence is not a whole number
            factory-evidence: [0]                       | Evidence is board sequences, which start at 1
            factory-contexts: [' ']                     | A memory context needs an id
            factory-ended: yesterday                    | factory-ended is not a date and time
            """)
    void aPropertyThatMakesNoEpisodeIsNamedButNotQuoted(String property, String reason) {
        int colon = property.indexOf(':');

        refusedEpisode(episodeNote(colon < 0 ? property : property.substring(0, colon), colon < 0 ? "" : property),
                reason);
    }

    @Test
    void anEpisodeNoteWithoutASummaryIsRefused() {
        refusedEpisode(episodeNote("factory-ended", "factory-ended: \"2026-12-01T10:00:00Z\"").replace(SECRET + "\n", ""),
                "An episode needs a summary");
    }

    private static void refused(String note, String reason) {
        assertThatExceptionOfType(UnreadableNote.class).isThrownBy(() -> ObsidianNotes.read(note))
            .withMessageContaining(reason)
            .withMessageNotContaining(SECRET);
    }

    private static void refusedEpisode(String note, String reason) {
        assertThatExceptionOfType(UnreadableNote.class).isThrownBy(() -> ObsidianNotes.readEpisode(note))
            .withMessageContaining(reason)
            .withMessageNotContaining(SECRET);
    }

    /** A valid episode note whose property {@code name} is replaced by {@code line}, or removed when it is empty. */
    private static String episodeNote(String name, String line) {
        String properties = """
                factory-tenant: "acme"
                factory-factory: "factory"
                factory-project: "Billing"
                factory-repository: "billing-api"
                factory-agent: "readiness"
                factory-contract-version: 3
                factory-work: "REQ-1"
                factory-step: "readiness#2"
                factory-first-attempt: 1
                factory-last-attempt: 2
                factory-outcome: "failed"
                factory-evidence: [2, 5]
                factory-lesson: "SECRET_PAYLOAD"
                factory-contexts: ["product:billing"]
                factory-ended: "2026-12-01T10:00:00Z"
                """;
        String others = properties.replaceFirst("(?m)^" + name + ":.*\n", "");
        return "---\n" + others + (line.isEmpty() ? "" : line + "\n") + "---\n" + SECRET + "\n";
    }

    private static Episode episode(String repository, String failureClass, String lesson) {
        return new Episode(new MemoryScope("acme", "factory", "Billing", repository), AgentId.READINESS, 3,
                new WorkId("REQ-1"), new StepKey("readiness#2"), 1, 2, EpisodeOutcome.FAILED, failureClass,
                List.of(2L, 5L), "#1 failed on invalid output; #2 succeeded", lesson,
                List.of(new ContextId("product:billing")), Instant.parse("2026-12-01T10:00:00Z"));
    }

    /** A valid note whose property {@code name} is replaced by {@code line}, or removed when it is empty. */
    private static String note(String name, String line) {
        String others = properties("").replaceFirst("(?m)^" + name + ":.*\n", "");
        return "---\n" + others + (line.isEmpty() ? "" : line + "\n") + "---\nInvoices are issued in EUR.\n";
    }

    /** The properties of a valid note, with {@code extra} lines added at the end. */
    private static String properties(String extra) {
        return """
                factory-id: "00000000-0000-0000-0000-000000000001"
                factory-context: "product:billing"
                factory-subject: "qa:currency"
                factory-type: "semantic"
                factory-status: "active"
                factory-confidence: 0.9
                factory-importance: 0.5
                factory-decay: 0.0
                factory-level: 0
                factory-pinned: true
                factory-reinforced: 0
                factory-producer: "human:human"
                factory-created: "2026-11-25T18:04:05Z"
                factory-revised: "2026-11-25T18:04:05Z"
                """ + extra;
    }

    private static Proposition proposition(UUID id, String text) {
        return new Proposition(id, new ContextId("product:billing"), "qa:currency", text, KnowledgeType.SEMANTIC, 0.9,
                0.5, 0, 0, PropositionStatus.ACTIVE, false, 0, List.of(new SourceRef(new WorkId("W-17"), 3)),
                "human:human", CREATED, REVISED, null, null, null);
    }
}
