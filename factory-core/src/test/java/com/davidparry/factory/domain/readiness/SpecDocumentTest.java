package com.davidparry.factory.domain.readiness;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.CatalogDraft.Criterion;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SpecDocumentTest {

    private static final String ROOT = """
            {"project":"petstore","includes":["billing.json","refunds.json"],"requirements":[
             {"id":"ASK-001","type":"ask_requirement","title":"Refunds","request":"Refunds are audited.",
              "derived":["REQ-001","REQ-009","REQ-010"],
              "proposals":[
               {"number":1,"title":"Audited refund","status":"accepted","requirement":"REQ-001"},
               {"number":2,"title":"Refund note","status":"pending","reason":"REQ-002 was deleted"},
               {"number":3,"title":"Refund limit","status":"rejected","reason":"it repeats REQ-001"},
               {"number":4,"title":"Old refund","status":"excluded","reason":"the attempt that wrote it failed"},
               {"number":5,"title":"Refund mail","status":"pending"}],
              "decomposition":{"confirmed":true,"ready":false}},
             {"id":"REQ-001","title":"Audited refund","parent":"ASK-001",
              "story":"As an auditor, I want refunds audited, so that the ledger holds.",
              "acceptanceCriteria":["Given a refund, when it is audited, then it is logged"],
              "acceptance":{"by":"user"}},
             {"id":"ASK-002","type":"ask_requirement","title":"Cards","request":"Cards are charged.","derived":[],
              "decomposition":{"confirmed":false,"ready":true}},
             {"id":"ASK-004","type":"ask_requirement","title":"Done","request":"Done.","derived":[],
              "decomposition":{"confirmed":true,"ready":true}},
             {"id":"REQ-003","title":"Standalone","story":"As an operator, I want a health check, so that I know.",
              "acceptanceCriteria":[]}]}
            """;

    private static final String BILLING = """
            {"requirements":[{"id":"REQ-010","title":"Invoice","parent":"ASK-001",
             "story":"As a clerk, I want invoices stored, so that they are found.",
             "acceptanceCriteria":["Given an invoice, when it is sent, then it is stored"]}]}
            """;

    @TempDir
    private Path directory;

    private Path folder() throws IOException {
        return Files.createDirectories(this.directory.resolve("requirements"));
    }

    private Path catalog() throws IOException {
        Path folder = folder();
        Files.writeString(folder.resolve("requirements.json"), ROOT);
        Files.writeString(folder.resolve("billing.json"), BILLING);
        return folder.resolve("requirements.json");
    }

    @Test
    void aMissingRootIsAnEmptyCatalogAndARootThatIsNotADocumentIsRefused() throws Exception {
        Path root = folder().resolve("requirements.json");
        SpecDocument empty = SpecDocument.load(root);

        assertThat(empty.entries()).isEmpty();
        assertThat(empty.files()).containsExactly("requirements.json");
        assertThat(empty.latestAsk()).isEmpty();
        assertThat(empty.place("Refunds")).isEqualTo(new SpecDocument.Placement("requirements.json", true));

        Files.writeString(root, "[]");
        assertThatThrownBy(() -> SpecDocument.load(root)).isInstanceOf(IOException.class)
                .hasMessage("not a requirements document");
        Files.writeString(root, "not json");
        assertThatThrownBy(() -> SpecDocument.load(root)).isInstanceOf(IOException.class)
                .hasMessage("not a requirements document").hasCauseInstanceOf(Exception.class);
        assertThatThrownBy(() -> SpecDocument.load(root, 0)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A catalog file has to hold at least one requirement.");
    }

    @Test
    void everyRequirementIsReadWithItsFileAcrossTheIncludes() throws Exception {
        SpecDocument document = SpecDocument.load(catalog());

        assertThat(document.entries()).extracting(SpecDocument.Entry::id)
                .containsExactly("ASK-001", "REQ-001", "ASK-002", "ASK-004", "REQ-003", "REQ-010");
        SpecDocument.Entry invoice = document.entries().getLast();
        assertThat(invoice.file()).isEqualTo("requirements/billing.json");
        assertThat(invoice.ask()).isFalse();
        assertThat(invoice.criteria()).containsExactly("Given an invoice, when it is sent, then it is stored");
        assertThat(invoice.wording()).hasSize(16);
        assertThat(document.entries().getFirst().ask()).isTrue();
        assertThat(document.files()).containsExactly("requirements.json", "billing.json", "refunds.json");
        assertThat(document.includes("billing.json")).isTrue();
        assertThat(document.includes(SpecDocument.TECHNICAL)).isFalse();
    }

    @Test
    void anIncludeThatCannotBeReadIsPassedOverAndTheRestStillReads() throws Exception {
        Path folder = folder();
        Path outside = Files.writeString(this.directory.resolve("outside.json"), BILLING);
        Files.writeString(folder.resolve("requirements.json"), """
                {"includes":["billing.json","billing.json","missing.json","../outside.json","./sub//nested.json",
                 ".","bad.json","list.json","link.json"],"requirements":[]}
                """);
        Files.writeString(folder.resolve("billing.json"), BILLING);
        Files.createDirectories(folder.resolve("sub"));
        Files.writeString(folder.resolve("sub").resolve("nested.json"), """
                {"includes":["../billing.json","../tail.json"],"requirements":[{"id":"REQ-020","title":"Nested"}]}
                """);
        Files.writeString(folder.resolve("tail.json"), "{\"requirements\":[{\"id\":\"REQ-021\",\"title\":\"Tail\"}]}");
        Files.writeString(folder.resolve("bad.json"), "not json");
        Files.writeString(folder.resolve("list.json"), "[]");
        Files.createSymbolicLink(folder.resolve("link.json"), outside);

        SpecDocument document = SpecDocument.load(folder.resolve("requirements.json"));

        assertThat(document.files()).containsExactly("requirements.json", "billing.json", "missing.json",
                "sub/nested.json", "tail.json", "bad.json", "list.json", "link.json");
        assertThat(document.entries()).extracting(SpecDocument.Entry::id).containsExactly("REQ-010", "REQ-020",
                "REQ-021");
        assertThat(document.entries().get(1).file()).isEqualTo("requirements/sub/nested.json");
    }

    @Test
    void anAskIsFoundByItsRequestOnlyWhileNothingIsWrittenUnderItOrConfirmed() throws Exception {
        SpecDocument document = SpecDocument.load(catalog());

        assertThat(document.emptyAsk(" Cards are charged. ")).contains("ASK-002");
        assertThat(document.emptyAsk("Refunds are audited.")).as("requirements are derived from it").isEmpty();
        assertThat(document.emptyAsk("Done.")).as("a person confirmed it").isEmpty();
        assertThat(document.emptyAsk("Nobody asked this.")).isEmpty();
        assertThat(document.emptyAsk(" ")).isEmpty();
        assertThat(document.emptyAsk(null)).isEmpty();
    }

    @Test
    void anAsksDerivedRequirementsConfirmationAndReadinessAreRead() throws Exception {
        SpecDocument document = SpecDocument.load(catalog());

        assertThat(document.derived("ASK-001")).containsExactly("REQ-001", "REQ-009", "REQ-010");
        assertThat(document.derived("REQ-001")).isEmpty();
        assertThat(document.derived("ASK-404")).isEmpty();
        assertThat(document.derived(null)).isEmpty();
        assertThat(document.confirmed("ASK-001")).isTrue();
        assertThat(document.confirmed("ASK-002")).isFalse();
        assertThat(document.confirmed("REQ-001")).isFalse();
        assertThat(document.confirmed("ASK-404")).isFalse();
        assertThat(document.ready("ASK-002")).isTrue();
        assertThat(document.ready("ASK-001")).isFalse();
        assertThat(document.ready("REQ-001")).isFalse();
        assertThat(document.ready("ASK-404")).isFalse();
    }

    @Test
    void theLatestAskIsTheHighestNumberWhereverItIsRead() throws Exception {
        assertThat(SpecDocument.load(catalog()).latestAsk()).contains("ASK-004");

        Path root = folder().resolve("requirements.json");
        Files.writeString(root, """
                {"requirements":[{"id":"ASK-","type":"ask_requirement"},{"id":"ASK-1a","type":"ask_requirement"},
                 {"id":"ASK-2","type":"ask_requirement"},{"id":"ASK-12345678901","type":"ask_requirement"},
                 {"id":"REQ-9"}]}
                """);
        assertThat(SpecDocument.load(root).latestAsk()).contains("ASK-2");
    }

    @Test
    void aPersonsApprovalAcceptsThePendingAndTheAcceptedProposals() throws Exception {
        SpecDocument document = SpecDocument.load(catalog());

        assertThat(document.approvable("ASK-001")).containsExactly(1, 2, 5);
        assertThat(document.approvable("ASK-002")).isEmpty();
        assertThat(document.approvable("REQ-001")).isEmpty();
        assertThat(document.approvable("ASK-404")).isEmpty();
        assertThat(document.pending()).isEqualTo(Map.of("ASK-001", List.of(2, 5)));
    }

    @Test
    void aNewAskGoesInTheRootUntilItIsFullThenInAFileOfItsOwn() throws Exception {
        Path root = catalog();

        assertThat(SpecDocument.load(root).place("Cards are charged.")).isEqualTo(
                new SpecDocument.Placement("requirements.json", true));

        SpecDocument full = SpecDocument.load(root, 2);
        assertThat(full.place("Cards are charged. Then mailed.")).isEqualTo(
                new SpecDocument.Placement("cards-are-charged.json", false));
        assertThat(full.place("Refunds: audited")).as("named by an include").isEqualTo(
                new SpecDocument.Placement("refunds-2.json", false));
        Files.writeString(root.resolveSibling("cards-are-charged.json"), "{}");
        assertThat(full.place("Cards are charged")).as("a file already there").isEqualTo(
                new SpecDocument.Placement("cards-are-charged-2.json", false));
        assertThat(full.place(null)).isEqualTo(new SpecDocument.Placement("request.json", false));
        assertThat(full.place("!!!")).isEqualTo(new SpecDocument.Placement("request.json", false));
        assertThat(full.place("x".repeat(60))).isEqualTo(new SpecDocument.Placement("x".repeat(48) + ".json", false));
        assertThat(full.place("Refund every audited card payment made by a returning customer in euros"))
                .isEqualTo(new SpecDocument.Placement("refund-every-audited-card-payment-made-by-a.json", false));
    }

    @Test
    void theOutlineShowsTheRequestEachRequirementAndWhatHoldsTheAskBack() throws Exception {
        SpecDocument document = SpecDocument.load(catalog());

        assertThat(document.outline("ASK-001")).isEqualTo("""
                ASK-001 in requirements/requirements.json: Refunds are audited.
                REQ-001 Audited refund (requirements/requirements.json, accepted by user)
                  As an auditor, I want refunds audited, so that the ledger holds.
                  - Given a refund, when it is audited, then it is logged
                REQ-010 Invoice (requirements/billing.json, not accepted)
                  As a clerk, I want invoices stored, so that they are found.
                  - Given an invoice, when it is sent, then it is stored
                Proposal 2 Refund note is pending: REQ-002 was deleted
                Proposal 3 Refund limit is rejected: it repeats REQ-001
                Proposal 5 Refund mail is pending""");
        assertThat(document.outline("REQ-001")).isEmpty();
        assertThat(document.outline("ASK-404")).isEmpty();
    }

    @Test
    void theRequestIsWhatFollowsAnArchitecturePicture() {
        assertThat(SpecDocument.request((String) null)).isEmpty();
        assertThat(SpecDocument.request(" Return a joke. ")).isEqualTo("Return a joke.");
        assertThat(SpecDocument.request("Architecture of petstore\nareas: web\n\nReturn a joke."))
                .isEqualTo("Return a joke.");
        assertThat(SpecDocument.request("Architecture of petstore only")).isEmpty();
        assertThat(SpecDocument.request("source-fingerprint: abc\n\nsource-fingerprint: def")).isEmpty();
    }

    @Test
    void thePersonsRequestOnABoardIsTheNewestTextTheCatalogStepDidNotWrite() {
        InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        WorkId work = new WorkId("REQ-9");
        BoardView board = new BoardView(memory, JsonFixtures.codec(), work);

        assertThat(SpecDocument.request(board)).isEmpty();

        memory.append(work, memory.head(work), Producer.source("run-intake"),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String", "Return a joke for a name.")));
        memory.append(work, memory.head(work), Producer.agent(AgentId.REQUIREMENTS_CATALOG.value()),
                List.of(new NewEntry(MemoryId.REQUIREMENTS, "String",
                        "Return a joke for a name.\nAC-1: Given a name, when asked, then a joke names it")));

        assertThat(SpecDocument.request(board)).isEqualTo("Return a joke for a name.");
    }

    @Test
    void eachCriterionOfAReplyBecomesARequirementWithItsScenariosKeptTogether() {
        List<SpecDocument.Drafted> drafted = SpecDocument.drafted(Arrays.asList(null, new Criterion("AC-1", null),
                new Criterion("AC-2", " "), new Criterion("AC-3", """
                        As a caller, I want a joke for a name, so that I laugh.
                        Given the name Ada
                        When GET /joke is called.
                        Then the reply is 200
                        And it names Ada
                        -
                        - AC-2: Given an empty name, when asked, then it is refused
                        Scenario: a heading only names what follows
                        Given x, when y, then z
                        """)));

        assertThat(drafted).containsExactly(new SpecDocument.Drafted("A joke for a name",
                "As a caller, I want a joke for a name, so that I laugh.", List.of(
                        "Given the name Ada, when GET /joke is called, then the reply is 200, and it names Ada",
                        "Given an empty name, when asked, then it is refused", "Given x, when y, then z")));
        assertThat(SpecDocument.drafted(null)).isEmpty();
    }

    @Test
    void criteriaThatTellTheSameStoryAreOneRequirementWithTheScenariosOfEach() {
        String story = "As a customer, I want to adopt a pet that is already in the catalog, so that the store records "
                + "that adoption.";
        String accepted = "Given a pet named \"Fido\" is in the catalog, when a customer adopts \"Fido\", then the "
                + "adoption is accepted.";
        String refused = "Given no pet named \"Fido\" is in the catalog, when a customer adopts \"Fido\", then the "
                + "adoption is refused.";
        String listing = "As a clerk, I want to list the pets, so that I can see them.";
        List<SpecDocument.Drafted> drafted = SpecDocument.drafted(List.of(new Criterion("AC-1", story + "\n" + accepted),
                new Criterion("AC-2", listing + "\nGiven two pets, when the clerk lists them, then both are shown."),
                new Criterion("AC-3", "as a CUSTOMER i want to adopt a pet that is already in the catalog so that the "
                        + "store records that adoption\n" + refused)));

        assertThat(drafted).containsExactly(
                new SpecDocument.Drafted("To adopt a pet that is already in the catalog", story,
                        List.of(accepted, refused)),
                new SpecDocument.Drafted("To list the pets", listing,
                        List.of("Given two pets, when the clerk lists them, then both are shown.")));
    }

    @Test
    void aStepWithNothingOpenOpensAScenarioAndPunctuationAloneIsDropped() {
        List<SpecDocument.Drafted> drafted = SpecDocument.drafted(List.of(new Criterion("AC-1", """
                As a clerk, so that the books close.
                When the month ends, then the books close
                ...
                Then it is done
                """)));

        assertThat(drafted.getFirst().title()).isEqualTo("As a clerk, so that the books close");
        assertThat(drafted.getFirst().criteria()).containsExactly("When the month ends, then the books close",
                ", then it is done");
    }

    @Test
    void aCriterionWithoutAStoryIsGivenOneAndATitleFromIt() {
        SpecDocument.Drafted drafted = SpecDocument.drafted(List.of(
                new Criterion("AC-1", "Given a, when b, then c"))).getFirst();

        assertThat(drafted.story()).isEqualTo("As a user, I want Given a, when b, then c, so that it is delivered.");
        assertThat(drafted.title()).isEqualTo("Given a, when b, then c");
        assertThat(drafted.criteria()).containsExactly("Given a, when b, then c");

        SpecDocument.Drafted wantLast = SpecDocument.drafted(List.of(
                new Criterion("AC-1", "So that it works, as a user I want logs"))).getFirst();
        assertThat(wantLast.title()).isEqualTo("Logs");

        SpecDocument.Drafted guest = SpecDocument.drafted(List.of(
                new Criterion("AC-1", "Given a visitor signed in as a guest\n\nWhen they check out, then they pay")))
                .getFirst();
        assertThat(guest.story()).as("a role alone is not a story")
                .startsWith("As a user, I want Given a visitor signed in as a guest When they check out");
        assertThat(guest.criteria()).as("a blank line does not end the scenario")
                .containsExactly("Given a visitor signed in as a guest, when they check out, then they pay");
    }

    @Test
    void aTitleIsCutAtAWordAndNumberingInFrontIsDropped() {
        String words = "a refund for every audited card payment made by a returning customer in euros today";
        assertThat(SpecDocument.drafted(List.of(new Criterion("AC-1",
                "As a clerk, I want " + words + ", so that it is done."))).getFirst().title())
                .isEqualTo("A refund for every audited card payment made by a returning customer in");
        assertThat(SpecDocument.drafted(List.of(new Criterion("AC-1",
                "As a clerk, I want " + "y".repeat(80) + ", so that it is done."))).getFirst().title())
                .isEqualTo("Y" + "y".repeat(71));
        assertThat(SpecDocument.drafted(List.of(new Criterion("AC-1",
                "1) as a clerk, so that. Given a, when b, then c"))).getFirst().title()).isEqualTo("As a clerk, so that");
        assertThat(SpecDocument.drafted(List.of(new Criterion("AC-1",
                "As a clerk, I want ; so that"))).getFirst().title()).isEqualTo("Request");
    }

    @Test
    void aCriterionIsPhrasedWhenItNamesAGivenAWhenAndAThen() {
        assertThat(SpecDocument.phrased("given a name when asked then a joke")).isTrue();
        assertThat(SpecDocument.phrased("Given a name, when asked")).isFalse();
        assertThat(SpecDocument.phrased("When asked, then a joke")).isFalse();
        assertThat(SpecDocument.phrased("Given a name, then a joke")).isFalse();
        assertThat(SpecDocument.phrased(null)).isFalse();
    }
}
