package com.davidparry.factory.domain.readiness;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SpecDocumentTest {

    private static final String CLEAN = """
            As an auditor, I want the refund recorded, so that the ledger stays correct.
            """;

    private static final String CRITERIA = """
            Given a refund, when it is audited, then the result is 1
            Given an empty refund, when it is audited, then it is refused
            """;

    @Test
    void anAskIsSplitIntoACleanRequirementAndASecondPassChangesNothing() throws Exception {
        Path catalog = Files.createTempDirectory("spec-doc").resolve("requirements").resolve("requirements.json");
        SpecDocument document = SpecDocument.load(catalog, "petstore-factory");

        assertThat(document.changed()).isFalse();
        assertThat(document.ask("  ")).isEqualTo("The request is empty.");
        assertThat(document.ask(null)).isEqualTo("The request is empty.");
        assertThat(document.create("Refunds", CLEAN, CRITERIA)).isEqualTo("Call requirement_ask before requirement_create.");
        assertThat(document.list()).isEqualTo("The catalog has no requirements.");
        assertThat(document.validate()).isEqualTo("spec: the requirements array is missing or empty");

        assertThat(document.ask("1. refunds are audited. Later the ledger closes.")).isEqualTo("ASK-001 recorded.");
        assertThat(document.decide()).isEqualTo("ASK-001 has no derived requirement.");
        assertThat(document.ask("1. refunds are audited. Later the ledger closes.")).isEqualTo("ASK-001 recorded.");
        assertThat(document.ask("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"))
                .contains("ASK-002 recorded.");
        assertThat(document.ask("word ".repeat(20))).contains("ASK-003 recorded.");
        assertThat(document.ask("1.")).contains("ASK-004 recorded.");
        assertThat(document.create(null, null, null))
                .isEqualTo("A requirement needs a title, a story, and at least one acceptance criterion.");
        assertThat(document.create(" ", CLEAN, CRITERIA))
                .isEqualTo("A requirement needs a title, a story, and at least one acceptance criterion.");
        assertThat(document.create("Refunds", " ", CRITERIA))
                .isEqualTo("A requirement needs a title, a story, and at least one acceptance criterion.");
        assertThat(document.create("Refunds", CLEAN, " \n "))
                .isEqualTo("A requirement needs a title, a story, and at least one acceptance criterion.");

        String created = document.create("Refunds", CLEAN.strip(), CRITERIA);
        assertThat(created).startsWith("REQ-001 recorded.").contains("clean");
        assertThat(document.validate()).isEqualTo("valid");
        assertThat(document.refine("REQ-001")).isEqualTo("clean");
        assertThat(document.decide()).isEqualTo("ASK-004 is ready.");
        assertThat(document.decide()).isEqualTo("ASK-004 is ready.");
        assertThat(document.ask("A later request names another capability.")).contains("ASK-005 recorded.");
        assertThat(document.list()).contains("ASK-001 ask pending").contains("REQ-001 requirement pending Refunds");

        document.store(catalog);
        String text = Files.readString(catalog);
        assertThat(text).contains("\"project\" : \"petstore-factory\"").contains("ask_requirement")
                .contains("actionable_requirement").contains("\"by\" : \"user\"");
        SpecDocument again = SpecDocument.load(catalog, "petstore-factory");
        assertThat(again.list()).isEqualTo(document.list());
        assertThat(again.validate()).isEqualTo("valid");
    }

    @Test
    void theArchitecturePictureStaysOutOfTheAskAndEachBehaviorStandsAlone() throws Exception {
        Path catalog = Files.createTempDirectory("spec-split").resolve("requirements").resolve("requirements.json");
        SpecDocument document = SpecDocument.load(catalog, "petstore-factory");

        assertThat(document.ask("""
                Architecture of https://example.com/petstore
                A pet store.

                Personalize a joke with the person's name.
                """)).contains("architecture overview");
        assertThat(document.ask("Commit source-fingerprint: abc is not the request.")).contains("architecture overview");
        assertThat(document.list()).isEqualTo("The catalog has no requirements.");

        document.ask("Personalize a joke with the person's name.");
        assertThat(document.create("Joke and a blank name", CLEAN.strip(), CRITERIA)).contains("title:")
                .contains("implemented and looked at");
        assertThat(document.create("Joke",
                "As a person, I want a joke in my name and a refusal when the name is blank, so that the joke is theirs.",
                CRITERIA)).contains("story:").contains("implemented and looked at");
        assertThat(document.create("Joke", CLEAN.strip(), """
                Given a name, when a joke is requested, then the joke uses that name
                Given a name, when a joke is requested, then the person receives a joke
                Given a blank name, when a joke is requested, then it is refused
                """)).contains("criteria:").contains("implemented and looked at");
        assertThat(document.decide()).contains("implemented and looked at");

        assertThat(document.create("Joke or a notice", CLEAN.strip(), CRITERIA)).contains("title:");
    }

    @Test
    void aCatalogReplyIsSavedAsBusinessRequirements() throws Exception {
        Path catalog = Files.createTempDirectory("spec-capture").resolve("requirements").resolve("requirements.json");
        SpecDocument document = SpecDocument.load(catalog, "petstore-factory");
        document.capture(null, null);
        document.capture("Personalize a joke.", List.of());
        assertThat(document.changed()).isFalse();

        String request = """
                Architecture of https://github.com/davidparry/petstore-factory
                source-fingerprint: abc

                Personalize a joke with the person's name.
                """;
        List<CatalogDraft.Criterion> criteria = new ArrayList<>();
        criteria.add(new CatalogDraft.Criterion("REQ-001", """
                As a user, I want to provide a name so that the system validates it is not empty.
                Given a name is provided, when the system checks the name, then it returns the name.
                Given an empty name is provided, when the system checks the name, then it returns an error message "Name is required".
                """));
        criteria.add(new CatalogDraft.Criterion(null, " "));
        criteria.add(null);
        criteria.add(new CatalogDraft.Criterion("AC-2", "Given a joke, when it is fetched, then the result is 1"));
        document.capture(request, criteria);
        document.store(catalog);

        String text = Files.readString(catalog);
        assertThat(text).contains("Personalize a joke with the person's name.")
                .contains("to provide a name")
                .contains("Name is required")
                .contains("actionable_requirement")
                .doesNotContain("source-fingerprint");
        SpecDocument again = SpecDocument.load(catalog, "petstore-factory");
        String listed = again.list();
        again.capture("A different request.", List.of(new CatalogDraft.Criterion("REQ-9",
                "As a user, I want another, so that it is counted.")));
        assertThat(again.list()).isEqualTo(listed);

        SpecDocument bare = SpecDocument.load(catalog.getParent().resolve("missing.json"), "petstore-factory");
        List<CatalogDraft.Criterion> blanks = new ArrayList<>();
        blanks.add(new CatalogDraft.Criterion("REQ-1", "  "));
        blanks.add(null);
        bare.capture("Architecture of the shop", blanks);
        assertThat(bare.list()).isEqualTo("The catalog has no requirements.");
        bare.capture("Architecture of the shop", List.of(new CatalogDraft.Criterion("REQ-1",
                "As a user, I want a joke, so that it is mine.")));
        assertThat(bare.list()).contains("ask").contains("requirement");

        SpecDocument pictured = SpecDocument.load(catalog.getParent().resolve("picture.json"), "petstore-factory");
        pictured.capture("""
                Architecture of https://example.com/petstore
                source-fingerprint: abc

                Architecture of the shop
                """, List.of(new CatalogDraft.Criterion("REQ-1",
                "As a user, I want a joke, so that it is mine.")));
        assertThat(pictured.list()).isEqualTo("The catalog has no requirements.");

        SpecDocument edges = SpecDocument.load(catalog.getParent().resolve("edges.json"), "petstore-factory");
        List<CatalogDraft.Criterion> partial = new ArrayList<>();
        partial.add(new CatalogDraft.Criterion("REQ-1", null));
        partial.add(new CatalogDraft.Criterion("REQ-2", """
                As a clerk I want the refund recorded
                Given a refund, when it is audited, then the result is 1
                """));
        partial.add(new CatalogDraft.Criterion("REQ-3", "As a clerk, so that the ledger stays."));
        edges.capture(null, partial);
        assertThat(edges.list()).contains("requirement");
    }

    @Test
    void aTechnicalDesignAddsRequirementsTheBusinessCatalogDidNotHave() throws Exception {
        Path catalog = Files.createTempDirectory("spec-technical").resolve("requirements").resolve("requirements.json");
        SpecDocument document = SpecDocument.load(catalog, "petstore-factory");
        document.ask("Personalize a joke with the person's name.");
        document.create("Name", "As a caller, I want to give a name, so that the joke is mine.",
                "Given a name, when a joke is requested, then the name is used\n"
                        + "Given an empty name, when a joke is requested, then it is refused");

        List<String> ids = document.addTechnical(List.of(new SpecDocument.Addition("Fetch the joke",
                "As a service, I want the joke fetched, so that the name can replace Chuck Norris.",
                "a name is present", "the joke is fetched", "the joke text is returned")));

        assertThat(ids).singleElement().isNotEqualTo("REQ-001");
        document.store(catalog);
        String stored = Files.readString(catalog);
        assertThat(stored).contains("technical_requirement").contains("Given a name is present, when the joke is fetched, then the joke text is returned");
        assertThat(document.validate()).isEqualTo("valid");
    }

    @Test
    void aDesignChoiceIsSentBackToBeRewordedAsBusinessBehavior() throws Exception {
        Path catalog = Files.createTempDirectory("spec-design").resolve("requirements").resolve("requirements.json");
        SpecDocument document = SpecDocument.load(catalog, "petstore-factory");
        document.ask("Personalize a joke with the person's name.");

        String created = document.create("Joke", CLEAN.strip(),
                "Given a blank name, when a joke is requested, then the response status is HTTP 400");

        assertThat(created).contains("later phase");
        assertThat(document.decide()).contains("later phase");
    }

    @Test
    void wordingAndStructureAreReportedUntilTheyAreFixed() throws Exception {
        Path catalog = Files.createTempDirectory("spec-broken").resolve("requirements.json");
        Files.writeString(catalog, """
                {"requirements":[
                  {"id":"nope","title":"","status":"draft","story":"","acceptanceCriteria":[],"type":"note","parent":"REQ-2"},
                  {"id":"REQ-","title":"T","status":"pending","story":"As a clerk, I want it, so that it is done",
                    "acceptanceCriteria":["when it happens"]},
                  {"id":"PHRASE","title":"P","status":"pending","story":"As a clerk, I want it, so that it is done",
                    "acceptanceCriteria":["when it is saved, then the result is 1","Given a start, then the result is 1","Given a start, when saved, the result is 1"]},
                  {"id":"REQ-x","title":"Vague","status":"pending","story":"It should should work",
                    "acceptanceCriteria":["Given a start, when it runs, then it should finish","Given \\"\\", when saved, then 0"]},
                  {"id":"REQ-0007","title":"T","status":"PENDING","story":"As a clerk, I want it, so that it is done",
                    "acceptanceCriteria":["Given a, when b, then it happens","Given a, when b and when c, then 1"]},
                  {"id":"REQ-0007","title":"T","status":"implemented","story":"should should",
                    "acceptanceCriteria":["Given \\"\\", when saved, then the result is 3"],"derived":["REQ-9"],
                    "featureFile":"features/x.feature","parent":"REQ-1"},
                  {"id":"ASK-009","type":"ask_requirement","title":"Ask","status":"pending",
                    "story":"As a requester, I want it, so that it is delivered",
                    "acceptanceCriteria":["Given a, when b, then 1"],"request":"","derived":["GONE","REQ-0007"]},
                  {"id":"REQ-2","title":"Child","status":"implemented","story":"As a clerk, I want it, so that it is done",
                    "acceptanceCriteria":["Given a value, when parsed, then NumberFormatException"],"parent":"ASK-009"},
                  {"id":"ASK-001","type":"ask_requirement","title":"Ask","status":"pending",
                    "story":"As a requester, I want it, so that it is delivered",
                    "acceptanceCriteria":["Given a, when b, then 1"],"request":"the words",
                    "derived":["REQ-3"],
                    "decomposition":{"mode":"automatic","state":"open","fingerprint":"abc","ready":false}},
                  {"id":"REQ-3","title":"Linked","status":"pending","story":"As a clerk, I want it, so that it is done",
                    "acceptanceCriteria":["Given a, when b, then 1"],"parent":"ASK-001"}
                ]}
                """);
        SpecDocument document = SpecDocument.load(catalog, "petstore-factory");

        assertThat(document.refine(null)).isEqualTo("No requirement with id ''.");
        assertThat(document.refine("missing")).contains("No requirement");
        assertThat(document.reword(null, "", "", "")).contains("No requirement");
        assertThat(document.reword("missing", "T", "", "")).contains("No requirement");
        assertThat(document.reword("REQ-0007", "", "", "")).isEqualTo("Name the title, the story, or the criteria to change.");
        assertThat(document.reword("REQ-0007", null, null, null)).isEqualTo("Name the title, the story, or the criteria to change.");
        assertThat(document.reword("REQ-0007", "Title", "", "")).contains("REQ-0007 reworded");
        assertThat(document.reword("REQ-", "", "",
                "Given a, when saved, then the result is 1\n \nGiven an empty value, when saved, then it is refused"))
                        .contains("REQ- reworded");
        assertThat(document.refine("REQ-0007")).contains("covers more than one action").contains("not concrete")
                .contains("only happy paths");
        assertThat(document.refine("REQ-")).isEqualTo("clean");
        assertThat(document.refine("nope")).contains("missing the actor");
        String issues = document.validate();
        assertThat(issues).contains("id must look like REQ-007").contains("title is missing").contains("user story is missing")
                .contains("at least one acceptance criterion").contains("status must be").contains("type must be")
                .contains("duplicate id").contains("derived, proposals, and questions")
                .contains("parent REQ-1 is not in the spec").contains("parent REQ-2 is not an ask_requirement")
                .contains("an ask must keep its original request text").contains("must name their featureFile")
                .contains("does not list it under derived").contains("derived requirement GONE")
                .contains("does not name it as parent").contains("must be phrased Given/When/Then");
        assertThat(document.refine("REQ-x")).contains("story: 'should'").contains("criterion").contains("state exactly what happens");
        assertThat(document.refine("PHRASE")).contains("only happy paths");

        assertThat(document.reword("REQ-2", "Renamed", "", "")).contains("REQ-2 reworded");
        assertThat(document.reword("ASK-009", "", "As a requester, I want the words, so that they stay", ""))
                .contains("ASK-009 reworded");
        assertThat(document.decide()).contains("derived requirement GONE");
        assertThat(document.create("Another", "As a clerk, I want another, so that it is counted",
                "Given a, when counted, then the result is 2")).contains("REQ-0008 recorded");
        document.store(catalog);
        assertThat(Files.readString(catalog)).contains("featureFile").doesNotContain("\"description\"");
    }

    @Test
    void aCatalogThatIsNotAnObjectAndABlankProjectAreRefused() throws Exception {
        Path directory = Files.createTempDirectory("spec-empty");
        Path catalog = directory.resolve("requirements.json");
        Files.writeString(catalog, "[]");

        assertThatThrownBy(() -> SpecDocument.load(catalog, "petstore-factory")).isInstanceOf(IOException.class);

        SpecDocument unnamed = SpecDocument.load(directory.resolve("missing.json"), null);
        assertThat(unnamed.validate()).contains("the project name is missing");
        SpecDocument blank = SpecDocument.load(directory.resolve("missing.json"), " ");
        assertThat(blank.validate()).contains("the project name is missing")
                .contains("the requirements array is missing or empty");
        assertThat(blank.decide()).isEqualTo("Call requirement_ask before requirement_decide.");
        blank.ask("refunds are audited");
        assertThat(blank.create("Refunds", "story", "Given a, when b, then 1")).contains("REQ-001 recorded")
                .contains("missing the actor").contains("only happy paths");
        assertThat(blank.reword("REQ-001", "", "As a clerk I want the refund", "Given a, when b, then the result is 1\n"
                + "Given an error, when b, then it is refused")).contains("missing the why");
        assertThat(blank.decide()).contains("the project name is missing");

        Path ready = Files.createTempDirectory("spec-wording").resolve("requirements.json");
        SpecDocument wording = SpecDocument.load(ready, "petstore-factory");
        wording.ask("refunds are audited");
        wording.create("Refunds", "As a clerk, I want the refund recorded, so that the ledger stays correct.",
                "Given a refund, when it is audited, then it should be 1\nGiven an empty refund, when it is audited, then it is refused");
        assertThat(wording.validate()).isEqualTo("valid");
        assertThat(wording.decide()).contains("'should'");
    }
}
