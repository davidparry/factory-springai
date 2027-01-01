package com.davidparry.factory.adapter.agent;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.DefaultResourceLoader;

import com.davidparry.factory.adapter.memory.InMemoryContextLocks;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.adapter.readiness.ArchitectureMemory;
import com.davidparry.factory.adapter.readiness.SpecMemory;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.longterm.GateAdmissionPolicy;
import com.davidparry.factory.domain.longterm.MemoryAdmissionService;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.SessionRepositories.TechnicalRequirement;
import com.davidparry.factory.domain.readiness.SpecDocument;
import com.davidparry.factory.domain.run.SessionIndex;
import com.davidparry.factory.testsupport.JsonFixtures;
import com.davidparry.factory.testsupport.RecordingAgentObserver;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.ListToolsResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.Tool;

import org.springframework.ai.tool.ToolCallback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CheckoutSessionsTest {

    private static final WorkId WORK = new WorkId("01b424cf-80d2-4375-ba77-872b87393d5d");

    private static final String URL = "https://github.com/davidparry/petstore-factory";

    private static final String WIDGET = "https://example.com/acme/widget";

    private static final String ROOT = "requirements/requirements.json";

    private static final String REFUND = """
            As an auditor, I want refunds audited, so that the ledger holds.
            Given a refund
            When it is audited
            Then it is logged
            """;

    private static final String NOTE = """
            As an auditor, I want a refund note, so that the reason is kept.
            Given a refund with a reason, when it is audited, then the note holds the reason
            """;

    private static final TechnicalRequirement LOG = new TechnicalRequirement("Log the refund",
            "As a service, I want each refund logged, so that the audit can read it.", "a refund is audited",
            "When it is stored", "then the log holds it");

    private static final String ACCEPT_ADOPTION =
            "Given an available pet, when adoption is requested, then the request is accepted and recorded";

    private static final String REFUSE_ADOPTION =
            "Given an adopted pet, when adoption is requested, then the request is refused and recorded";

    @TempDir
    private Path sandbox;

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final Map<Path, FakeSpecServer> servers = new ConcurrentHashMap<>();

    @Test
    void aBlankSandboxIsRefusedAndABoardWithoutARepositoryDoesNothing() {
        assertThatThrownBy(() -> new CheckoutSessions(List.of(), " "))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("A sandbox directory is required.");
        assertThatThrownBy(() -> new CheckoutSessions(List.of(), null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("A sandbox directory is required.");
        assertThatThrownBy(() -> new CheckoutSessions(null, "target/agent-sandbox"))
                .isInstanceOf(NullPointerException.class);

        CheckoutSessions sessions = new CheckoutSessions(List.of(), "target/agent-sandbox");
        assertThat(sessions.prepare(board("AC-1: Refunds are audited."))).isEmpty();
        assertThat(sessions.forAgent(AgentId.DESIGN_COMPONENTS, WORK)).isEmpty();
        assertThat(sessions.forAgent(AgentId.READINESS, WORK)).isEmpty();
        assertThat(sessions.forAgent(AgentId.REQUIREMENTS_CATALOG, WORK)).isEmpty();
    }

    @Test
    void anEmptyClientListWithAUrlOnTheBoardIsAClarification() {
        McpSyncClient down = mock(McpSyncClient.class);
        when(down.listTools()).thenThrow(new IllegalStateException("down"));
        McpSyncClient other = mock(McpSyncClient.class);
        when(other.listTools()).thenReturn(new ListToolsResult(List.of(Tool.builder("lookup").description("x")
                .inputSchema(Map.of("type", "object")).build()), null));
        CheckoutSessions sessions = new CheckoutSessions(List.of(down, other), this.sandbox.toString());

        assertThat(sessions.open(board("Use " + URL))).contains("The git server is not configured.");
        assertThat(sessions.prepare(board("Use " + URL))).contains("The git server is not configured.");
        assertThat(sessions.prepare(board("Use " + URL))).contains("The git server is not configured.");

        CheckoutSessions found = new CheckoutSessions(List.of(down, other, gitThatClones()), this.sandbox.toString(),
                specSessions());
        assertThat(found.prepare(board("Use " + URL))).isEmpty();
        assertThat(found.forAgent(AgentId.REQUIREMENTS_CATALOG, WORK)).isNotEmpty();
        assertThat(found.forAgent(AgentId.DESIGN_COMPONENTS, WORK))
                .as("the design steps are given the checkout's spec tools").isNotEmpty();
        assertThat(found.forAgent(AgentId.READINESS, WORK)).as("the judge gets none").isEmpty();
        assertThat(found.forAgent(AgentId.BUILD_CHECK, WORK)).as("a step with no pack gets none").isEmpty();
    }

    @Test
    void theRequestIsRecordedAsAnAskAndTheReplyIsWrittenUnderItThroughTheServer() throws Exception {
        RecordingAgentObserver observer = new RecordingAgentObserver();
        CheckoutSessions sessions = sessions(observer, SpecDocument.MAX_PER_FILE, specSessions(this.servers));
        BoardView board = requested("Refunds are audited.");
        Path checkout = checkout("petstore-factory");

        assertThat(sessions.prepare(board)).isEmpty();
        FakeSpecServer server = this.servers.get(checkout);
        assertThat(server.calls()).as("an empty catalog is not checked").containsExactly(
                "requirement_create {\"file\":\"" + ROOT + "\",\"request\":\"Refunds are audited.\"}");

        assertThat(sessions.write(board, draft(REFUND))).containsExactly("petstore-factory ASK-001");
        SpecDocument catalog = SpecDocument.load(catalog(checkout));
        assertThat(catalog.entries()).extracting(SpecDocument.Entry::id, SpecDocument.Entry::file)
                .containsExactly(tuple("ASK-001", ROOT), tuple("REQ-001", ROOT));
        assertThat(catalog.derived("ASK-001")).containsExactly("REQ-001");
        assertThat(server.calls()).endsWith("requirement_create {\"acceptance_criteria\":[\"Given a refund, when it is"
                + " audited, then it is logged\"],\"file\":\"" + ROOT + "\",\"parent\":\"ASK-001\",\"story\":\"As an"
                + " auditor, I want refunds audited, so that the ledger holds.\",\"title\":\"Refunds audited\"}",
                "validate_spec {}");
        assertThat(sessions.criteria(board)).containsExactly("AC-1: Given a refund, when it is audited, then it is logged");

        assertThat(sessions.unconfirmed(board)).as("nothing is confirmed before the board records the ask").isEmpty();
        recorded("petstore-factory ASK-001");
        assertThat(sessions.unconfirmed(board)).contains("""
                petstore-factory:
                ASK-001 in requirements/requirements.json: Refunds are audited.
                REQ-001 Refunds audited (requirements/requirements.json, accepted by automatic)
                  As an auditor, I want refunds audited, so that the ledger holds.
                  - Given a refund, when it is audited, then it is logged""");

        assertThat(sessions.confirm(board)).isEmpty();
        assertThat(server.calls().getLast()).isEqualTo(
                "requirement_decide {\"accept\":[1],\"by\":\"user\",\"complete\":true,\"confirmed\":true,\"id\":\"ASK-001\"}");
        SpecDocument confirmed = SpecDocument.load(catalog(checkout));
        assertThat(confirmed.confirmed("ASK-001")).isTrue();
        assertThat(confirmed.ready("ASK-001")).isTrue();
        assertThat(confirmed.outline("ASK-001")).contains("accepted by user");
        assertThat(sessions.unconfirmed(board)).isEmpty();
        assertThat(observer.mcpCalls()).containsExactly("requirements.catalog/clone_repository/traced",
                "requirements.catalog/requirement_create/traced", "requirements.catalog/requirement_create/traced",
                "requirements.catalog/validate_spec/traced", "requirements.catalog/requirement_decide/traced");
    }

    @Test
    void aRerunTakesBackWhatThisRunRecordedAndTakesUpAnAskNothingWasWrittenUnder() throws Exception {
        CheckoutSessions sessions = sessions();
        BoardView board = requested("Refunds are audited.");
        Path checkout = checkout("petstore-factory");

        assertThat(sessions.prepare(board)).isEmpty();
        assertThat(sessions.prepare(board)).isEmpty();
        assertThat(this.servers.get(checkout).calls()).as("an attempt that wrote nothing leaves its ask to the next")
                .filteredOn(call -> call.startsWith("requirement_create")).hasSize(1);

        sessions.write(board, draft(REFUND));
        recorded("garbage\n\nwidget ASK-001\npetstore-factory ASK-404\npetstore-factory ASK-001");
        assertThat(sessions.prepare(board)).isEmpty();

        assertThat(SpecDocument.load(catalog(checkout)).entries()).extracting(SpecDocument.Entry::id)
                .containsExactly("ASK-002");
        assertThat(this.servers.get(checkout).calls()).contains("requirement_delete {\"cascade\":true,\"id\":\"ASK-001\"}")
                .noneMatch(call -> call.contains("ASK-404"));
        assertThat(sessions.write(board, draft(NOTE))).containsExactly("petstore-factory ASK-002");
        assertThat(sessions.release()).as("a server that gives no name and version leaves it blank").isEmpty();
    }

    @Test
    void aNewProjectsEmptyCatalogIsNotCheckedBeforeItsFirstAsk() throws Exception {
        Path checkout = checkout("petstore-factory");
        Files.createDirectories(checkout.resolve("requirements"));
        Files.writeString(catalog(checkout), "{\"project\":\"petstore-factory\",\"requirements\":[]}");
        FakeSpecServer server = server("petstore-factory");
        server.invalid("spec: the requirements array is missing or empty");
        CheckoutSessions sessions = sessions();

        assertThat(sessions.prepare(requested("Refunds are audited."))).isEmpty();
        assertThat(server.calls()).noneMatch(call -> call.startsWith("validate_spec"));
        assertThat(SpecDocument.load(catalog(checkout)).entries()).extracting(SpecDocument.Entry::id)
                .containsExactly("ASK-001");
    }

    @Test
    void aCatalogThatDoesNotValidateOrAnAskTheServerRefusesIsTheClarification() throws Exception {
        Path checkout = checkout("petstore-factory");
        Files.createDirectories(checkout.resolve("requirements"));
        Files.writeString(catalog(checkout), """
                {"project":"petstore-factory","requirements":[{"id":"REQ-007","title":"Health",
                 "acceptanceCriteria":["Given the service, when it is asked, then it answers"]}]}
                """);
        FakeSpecServer server = server("petstore-factory");
        CheckoutSessions sessions = sessions();
        BoardView board = requested("Refunds are audited.");

        server.invalid("REQ-007 has no story", "ASK-003 is listed twice");
        assertThat(sessions.prepare(board)).contains("The requirements catalog in petstore-factory does not pass the"
                + " spec tool's validation: REQ-007 has no story; ASK-003 is listed twice. Correct it in the"
                + " repository, then answer.");
        assertThat(sessions.forAgent(AgentId.REQUIREMENTS_CATALOG, WORK)).as("the step does not run").isEmpty();

        server.invalid();
        server.refuse("requirement_create", "the request is empty");
        assertThat(sessions.prepare(board))
                .contains("The spec server refused the catalog step in petstore-factory: the request is empty");

        server.allow("requirement_create");
        int calls = server.calls().size();
        BoardView overview = requested("Architecture of petstore-factory\nareas: web");
        assertThat(sessions.prepare(overview)).isEmpty();
        assertThat(server.calls()).as("an overview without a request records no ask").hasSize(calls);
    }

    @Test
    void aReplyTheServerRefusesIsTakenBackAndFailsTheAttemptWithoutQuotingIt() throws Exception {
        CheckoutSessions sessions = sessions();
        BoardView board = requested("Refunds are audited.");
        sessions.prepare(board);
        CatalogDraft draft = draft(REFUND, "As an auditor, I want a refund note, so that it is kept.\n"
                + "The note Ada wrote is shown");

        assertThatThrownBy(() -> sessions.write(board, draft)).isInstanceOfSatisfying(StepFailureException.class,
                failure -> {
                    assertThat(failure.failure().reason()).isEqualTo(ReasonCode.SPEC_REFUSED.code());
                    assertThat(failure.failure().detail()).isEqualTo("the spec server refused what the attempt"
                            + " wrote in petstore-factory: acceptance criterion \"...\" is not Given/When/Then");
                });
        assertThat(SpecDocument.load(catalog(checkout("petstore-factory"))).entries())
                .as("the ask and the requirement written under it are taken back").isEmpty();
        assertThat(sessions.write(board, draft(REFUND))).as("the attempt is over").isEmpty();
    }

    @Test
    void aReplyThatLeavesTheCatalogInvalidOrWritesNothingIsTakenBack() throws Exception {
        FakeSpecServer server = server("petstore-factory");
        CheckoutSessions sessions = sessions();
        BoardView board = requested("Refunds are audited.");
        sessions.prepare(board);

        server.invalid("REQ-001 repeats a requirement of another ask");
        assertThatThrownBy(() -> sessions.write(board, draft(REFUND))).isInstanceOfSatisfying(
                StepFailureException.class, failure -> assertThat(failure.failure().detail()).isEqualTo(
                        "the spec server refused what the attempt wrote in petstore-factory: validate_spec found"
                                + " REQ-001 repeats a requirement of another ask"));
        assertThat(SpecDocument.load(catalog(checkout("petstore-factory"))).entries()).isEmpty();

        server.invalid();
        assertThat(sessions.prepare(board)).isEmpty();
        assertThat(sessions.write(board, new CatalogDraft(List.of())))
                .as("an ask nothing was written under is taken back").isEmpty();
        assertThat(SpecDocument.load(catalog(checkout("petstore-factory"))).entries()).isEmpty();
    }

    @Test
    void whatTheCatalogAgentWroteItselfIsKeptAndNotWrittenAgain() throws Exception {
        CheckoutSessions sessions = sessions();
        BoardView board = requested("Refunds are audited.");
        sessions.prepare(board);
        server("petstore-factory").call("requirement_create", Map.of("parent", "ASK-001", "title", "Audited refund",
                "story", "As an auditor, I want refunds audited, so that the ledger holds.", "acceptance_criteria",
                List.of("Given a refund, when it is audited, then it is logged"), "file", ROOT));

        assertThat(sessions.write(board, draft(REFUND, NOTE))).containsExactly("petstore-factory ASK-001");
        assertThat(SpecDocument.load(catalog(checkout("petstore-factory"))).derived("ASK-001"))
                .containsExactly("REQ-001");
    }

    @Test
    void anAskGoesInAFileOfItsOwnOnceTheRootIsFull() throws Exception {
        Path checkout = checkout("petstore-factory");
        Files.createDirectories(checkout.resolve("requirements"));
        Files.writeString(catalog(checkout), """
                {"project":"petstore-factory","requirements":[{"id":"REQ-001","title":"Health",
                 "story":"As an operator, I want a health check, so that I know it runs.",
                 "acceptanceCriteria":["Given the service, when it is asked, then it answers"]}]}
                """);
        CheckoutSessions sessions = sessions(AgentObserver.none(), 1, specSessions(this.servers));
        BoardView board = requested("Refunds are audited.");

        assertThat(sessions.prepare(board)).isEmpty();
        assertThat(sessions.write(board, draft(REFUND))).containsExactly("petstore-factory ASK-001");

        SpecDocument catalog = SpecDocument.load(catalog(checkout));
        String area = "requirements/refunds-are-audited.json";
        assertThat(catalog.files()).containsExactly("requirements.json", "refunds-are-audited.json");
        assertThat(catalog.entries()).extracting(SpecDocument.Entry::id, SpecDocument.Entry::file).containsExactly(
                tuple("REQ-001", ROOT), tuple("ASK-001", area), tuple("REQ-002", area));
        assertThat(this.servers.get(checkout).calls()).as("the server puts the file in the catalog")
                .contains("include_add {\"path\":\"" + area + "\"}");
    }

    @Test
    void theTechnicalDesignIsWrittenThroughTheServerUnderTheRunsAsk() throws Exception {
        CheckoutSessions sessions = sessions();
        BoardView board = requested("Refunds are audited.");
        FakeSpecServer server = server("petstore-factory");
        Path checkout = checkout("petstore-factory");
        Path design = checkout.resolve("design").resolve("technical-design.md");
        sessions.prepare(board);
        sessions.write(board, draft(REFUND));
        recorded("widget ASK-001\npetstore-factory ASK-404\npetstore-factory ASK-001");
        sessions.confirm(board);

        sessions.beginDesign(board);
        server.call("requirement_create", Map.of("title", "Health", "story",
                "As an operator, I want a health check, so that I know it runs.", "acceptance_criteria",
                List.of("Given the service, when it is asked, then it answers")));
        sessions.acceptDesign(board, "  The service logs each audited refund.  ", List.of(LOG));

        SpecDocument catalog = SpecDocument.load(catalog(checkout));
        assertThat(catalog.files()).containsExactly("requirements.json", "technical.json");
        assertThat(catalog.entries()).extracting(SpecDocument.Entry::id, SpecDocument.Entry::file).containsExactly(
                tuple("ASK-001", ROOT), tuple("REQ-001", ROOT), tuple("REQ-002", ROOT),
                tuple("REQ-003", "requirements/technical.json"));
        assertThat(catalog.derived("ASK-001")).containsExactly("REQ-001", "REQ-003");
        assertThat(catalog.confirmed("ASK-001") && catalog.ready("ASK-001"))
                .as("a technical requirement leaves the confirmed ask ready").isTrue();
        assertThat(server.calls()).contains("requirement_create {\"acceptance_criteria\":[\"Given a refund is audited,"
                + " when it is stored, then the log holds it\"],\"file\":\"requirements/technical.json\",\"parent\":"
                + "\"ASK-001\",\"story\":\"As a service, I want each refund logged, so that the audit can read it.\","
                + "\"title\":\"Log the refund\"}");
        assertThat(Files.readString(design)).isEqualTo("""
                # Technical design

                The service logs each audited refund.

                ## REQ-003

                Log the refund

                Given a refund is audited, when it is stored, then the log holds it
                """);

        sessions.beginDesign(board);
        TechnicalRequirement keep = new TechnicalRequirement("Keep the log",
                "As a service, I want the log kept, so that it lasts.", "a log", "a day ends", "it is kept");
        server.call("requirement_create", Map.of("parent", "ASK-001", "title", keep.title(), "story",
                keep.story(), "acceptance_criteria", List.of(keep.criterion()), "file", "requirements/technical.json"));
        sessions.acceptDesign(board, null, List.of(keep));
        assertThat(Files.readString(design)).as("what the design agent wrote is the design's; nothing is added")
                .isEqualTo("# Technical design\n\n\n## REQ-004\n\nKeep the log\n\nGiven a log, when a day ends, then"
                        + " it is kept\n");
        assertThat(SpecDocument.load(catalog(checkout)).derived("ASK-001")).containsExactly("REQ-001", "REQ-003",
                "REQ-004");

        sessions.acceptDesign(board, " ", List.of());
        assertThat(Files.readString(design)).isEqualTo("# Technical design\n\n");

        server.call("requirement_delete", Map.of("id", "REQ-004"));
        server.refuse("requirement_create", "the title repeats REQ-003");
        sessions.beginDesign(board);
        assertThatThrownBy(() -> sessions.acceptDesign(board, "design", List.of(keep))).isInstanceOfSatisfying(
                StepFailureException.class, failure -> {
                    assertThat(failure.failure().reason()).isEqualTo(ReasonCode.SPEC_REFUSED.code());
                    assertThat(failure.failure().detail()).isEqualTo("the spec server refused what the attempt"
                            + " wrote in petstore-factory: the title repeats REQ-003");
                });
        assertThat(server.calls()).as("a proposal pending before the attempt is not the attempt's to set aside")
                .noneMatch(call -> call.contains("\"exclude\""));

        server.allow("requirement_create");
        server.invalid("REQ-005 is outside the request");
        sessions.beginDesign(board);
        assertThatThrownBy(() -> sessions.acceptDesign(board, "design", List.of(keep))).isInstanceOfSatisfying(
                StepFailureException.class, failure -> assertThat(failure.failure().detail()).isEqualTo(
                        "the spec server refused what the attempt wrote in petstore-factory: validate_spec found"
                                + " REQ-005 is outside the request"));
        SpecDocument after = SpecDocument.load(catalog(checkout));
        assertThat(after.entries()).extracting(SpecDocument.Entry::id).doesNotContain("REQ-005");
        assertThat(after.pending()).isEqualTo(Map.of("ASK-001", List.of(3)));
        assertThat(server.calls()).endsWith("requirement_delete {\"id\":\"REQ-005\"}",
                "requirement_decide {\"exclude\":[{\"number\":4,\"reason\":\"the attempt that wrote it failed\"}],"
                        + "\"id\":\"ASK-001\"}");
    }

    @Test
    void aNarrativeKeepsBothConfirmedOutcomesUnderTheirExistingRequirementWithoutWritingACatalogFile()
            throws Exception {
        CheckoutSessions sessions = sessions();
        BoardView board = confirmedAdoption(sessions);
        Path checkout = checkout("petstore-factory");
        FakeSpecServer server = server("petstore-factory");
        int calls = server.calls().size();

        sessions.beginDesign(board);
        sessions.acceptDesign(board, "REQ-001 records both accepted and refused adoption requests.", List.of());

        SpecDocument catalog = SpecDocument.load(catalog(checkout));
        assertThat(catalog.derived("ASK-001")).containsExactly("REQ-001");
        assertThat(catalog.confirmed("ASK-001") && catalog.ready("ASK-001")).isTrue();
        assertThat(sessions.written(board)).singleElement().satisfies(requirement -> {
            assertThat(requirement.id()).isEqualTo("REQ-001");
            assertThat(requirement.criteria()).containsExactly(ACCEPT_ADOPTION, REFUSE_ADOPTION);
        });
        assertThat(checkout.resolve("requirements/technical.json")).doesNotExist();
        assertThat(Files.readString(checkout.resolve("design/technical-design.md")))
                .isEqualTo("# Technical design\n\nREQ-001 records both accepted and refused adoption requests.\n");
        assertThat(server.calls().subList(calls, server.calls().size())).containsExactly("validate_spec {}");
    }

    @Test
    void technicalProposalsCannotRepeatEitherCatalogOutcomeButCanAddADifferentObligation() throws Exception {
        CheckoutSessions sessions = sessions();
        BoardView board = confirmedAdoption(sessions);
        Path checkout = checkout("petstore-factory");
        FakeSpecServer server = server("petstore-factory");
        TechnicalRequirement repeatAccept = new TechnicalRequirement("Accept and keep", "Record the answer.",
                "an available pet", "adoption is requested", "the request is accepted and recorded");
        TechnicalRequirement repeatRefuse = new TechnicalRequirement("Refuse and keep", "Record the answer.",
                "GIVEN an ADOPTED   pet:", "WHEN adoption is requested!", "Then the request is refused and recorded.");
        TechnicalRequirement retain = new TechnicalRequirement("Retain the refusal", "Retain the recorded refusal.",
                "an adopted pet", "adoption is requested", "the recorded refusal is retained for thirty days");
        int calls = server.calls().size();

        for (TechnicalRequirement repeat : List.of(repeatAccept, repeatRefuse)) {
            sessions.beginDesign(board);
            assertThatThrownBy(() -> sessions.acceptDesign(board, "design", List.of(retain, repeat)))
                    .isInstanceOfSatisfying(StepFailureException.class, failure -> {
                        assertThat(failure.failure().reason()).isEqualTo(ReasonCode.SCHEMA_INVALID.code());
                        assertThat(failure.failure().detail()).contains("repeats REQ-001");
                    });
        }
        assertThat(server.calls()).hasSize(calls);
        assertThat(checkout.resolve("requirements/technical.json")).doesNotExist();
        assertThat(checkout.resolve("design/technical-design.md")).doesNotExist();

        sessions.beginDesign(board);
        sessions.acceptDesign(board, "Retain the recorded refusal from REQ-001.", List.of(retain));
        assertThat(SpecDocument.load(catalog(checkout)).derived("ASK-001")).containsExactly("REQ-001", "REQ-002");
        assertThat(sessions.written(board)).satisfiesExactly(
                business -> assertThat(business.criteria()).containsExactly(ACCEPT_ADOPTION, REFUSE_ADOPTION),
                technical -> assertThat(technical.criteria()).containsExactly(retain.criterion()));
        assertThat(Files.readString(checkout.resolve("design/technical-design.md")))
                .contains("## REQ-002", retain.criterion());
    }

    @Test
    void aDirectTechnicalWriteThatRepeatsTheCatalogIsTakenBackBeforeDesignIsRecorded() throws Exception {
        CheckoutSessions sessions = sessions();
        BoardView board = confirmedAdoption(sessions);
        Path checkout = checkout("petstore-factory");
        FakeSpecServer server = server("petstore-factory");
        sessions.beginDesign(board);
        server.call("include_add", Map.of("path", "requirements/technical.json"));
        server.call("requirement_create", Map.of("parent", "ASK-001", "title", "Record the accepted adoption", "story",
                "As a shopper, I want the answer recorded, so that I can check it.", "acceptance_criteria",
                List.of(ACCEPT_ADOPTION), "file", "requirements/technical.json"));
        assertThat(SpecDocument.load(catalog(checkout)).derived("ASK-001")).containsExactly("REQ-001", "REQ-002");

        assertThatThrownBy(() -> sessions.acceptDesign(board, "design", List.of()))
                .isInstanceOfSatisfying(StepFailureException.class,
                        failure -> assertThat(failure.failure().detail()).contains("repeats REQ-001"));
        assertThat(SpecDocument.load(catalog(checkout)).derived("ASK-001")).containsExactly("REQ-001");
        assertThat(server.calls()).contains("requirement_delete {\"id\":\"REQ-002\"}");
        assertThat(checkout.resolve("design/technical-design.md")).doesNotExist();

        sessions.beginDesign(board);
        server.call("requirement_create", Map.of("parent", "ASK-001", "title", "Record the accepted adoption", "story",
                "As a shopper, I want the answer recorded, so that I can check it.", "acceptance_criteria",
                List.of(ACCEPT_ADOPTION), "file", "requirements/technical.json"));
        server.refuse("requirement_delete", "cannot take the write back");
        assertThatThrownBy(() -> sessions.acceptDesign(board, "design", List.of()))
                .isInstanceOf(StepFailureException.class)
                .satisfies(failure -> assertThat(failure.getSuppressed()).isNotEmpty());
        server.allow("requirement_delete");
    }

    private BoardView confirmedAdoption(CheckoutSessions sessions) {
        BoardView board = requested("Record adoption requests whether accepted or refused.");
        sessions.prepare(board);
        String story = "As a shopper, I want my adoption requests recorded, so that I know the outcome.";
        sessions.write(board, draft(story + "\n" + ACCEPT_ADOPTION + "\n" + REFUSE_ADOPTION));
        recorded("petstore-factory ASK-001");
        assertThat(sessions.confirm(board)).isEmpty();
        return board;
    }

    @Test
    void aTechnicalRequirementGoesUnderTheNewestAskOrNoneWhenTheRunRecordedNone() throws Exception {
        Path petstore = checkout("petstore-factory");
        Files.createDirectories(petstore.resolve("requirements"));
        Files.writeString(catalog(petstore), """
                {"project":"petstore-factory","requirements":[
                 {"id":"ASK-007","type":"ask_requirement","title":"Refunds","request":"Refunds are audited.","derived":[]},
                 {"id":"ASK-002","type":"ask_requirement","title":"Cards","request":"Cards are charged.","derived":[]}]}
                """);
        CheckoutSessions restarted = sessions();
        BoardView board = board("Use " + URL + " and " + WIDGET);

        assertThat(restarted.write(board, draft(REFUND))).as("no catalog attempt ran here").isEmpty();
        restarted.beginDesign(board);
        restarted.acceptDesign(board, "design", List.of(LOG));
        assertThat(SpecDocument.load(catalog(petstore)).derived("ASK-007")).containsExactly("REQ-001");
        assertThat(checkout("widget")).as("a repository that was never checked out").doesNotExist();

        WorkId later = new WorkId("5f295c36-b7bc-4454-bf7b-ad897762f2f8");
        Path empty = this.sandbox.resolve(later.value()).resolve("petstore-factory");
        Files.createDirectories(empty.resolve("requirements"));
        Files.writeString(catalog(empty), "{\"project\":\"petstore-factory\",\"requirements\":[]}");
        restarted.acceptDesign(board(later, "Use " + URL), "design", List.of(LOG));
        assertThat(SpecDocument.load(catalog(empty)).entries()).extracting(SpecDocument.Entry::id,
                SpecDocument.Entry::file).containsExactly(tuple("REQ-001", "requirements/technical.json"));
        assertThat(this.servers.get(empty).calls()).filteredOn(call -> call.startsWith("requirement_create"))
                .singleElement().asString().doesNotContain("parent");
    }

    @Test
    void aTechnicalDesignWithoutASpecServerIsOnlyItsNarrativeAndAFileInTheWayIsReported() throws Exception {
        CheckoutSessions bare = new CheckoutSessions(List.of(gitThatClones()), this.sandbox.toString());
        BoardView board = board("Use " + URL);
        Path checkout = checkout("petstore-factory");
        Path design = checkout.resolve("design").resolve("technical-design.md");

        assertThatThrownBy(() -> bare.acceptDesign(null, "design", List.of())).isInstanceOf(NullPointerException.class);
        bare.acceptDesign(board, "design", List.of(LOG));
        assertThat(checkout).as("no checkout, nothing to write into").doesNotExist();

        assertThat(bare.prepare(board)).isEmpty();
        bare.beginDesign(board);
        bare.acceptDesign(board, "The service logs each refund.", List.of(LOG));
        assertThat(Files.readString(design)).isEqualTo("# Technical design\n\nThe service logs each refund.\n");
        assertThat(SpecDocument.load(catalog(checkout)).entries()).isEmpty();

        Files.delete(design);
        Files.delete(design.getParent());
        Files.writeString(design.getParent(), "not a folder");
        assertThatThrownBy(() -> bare.acceptDesign(board, "design", List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Could not write the technical design for " + checkout);
    }

    @Test
    void aTechnicalFileTheSpecServerCannotIncludeFailsTheAttempt() {
        CheckoutSessions sessions = sessions();
        BoardView board = requested("Refunds are audited.");
        sessions.prepare(board);
        sessions.write(board, draft(REFUND));
        server("petstore-factory").refuse("include_add", "requirements/technical.json escapes the spec directory");

        assertThatThrownBy(() -> sessions.acceptDesign(board, "design", List.of(LOG))).isInstanceOfSatisfying(
                StepFailureException.class, failure -> assertThat(failure.failure().detail()).isEqualTo(
                        "the spec server refused what the attempt wrote in petstore-factory:"
                                + " requirements/technical.json escapes the spec directory"));
    }

    @Test
    void confirmationNamesWhatStillHoldsEachAskBack() throws Exception {
        Path checkout = checkout("petstore-factory");
        Files.createDirectories(checkout.resolve("requirements"));
        Files.writeString(catalog(checkout), """
                {"project":"petstore-factory","requirements":[
                 {"id":"ASK-001","type":"ask_requirement","title":"Refunds","request":"Refunds are audited.",
                  "derived":["REQ-001"],"proposals":[
                   {"number":1,"title":"Audited refund","status":"accepted","requirement":"REQ-001"},
                   {"number":2,"title":"Refund limit","status":"rejected","reason":"it repeats REQ-001"}]},
                 {"id":"REQ-001","title":"Audited refund","parent":"ASK-001",
                  "story":"As an auditor, I want refunds audited, so that the ledger holds.",
                  "acceptanceCriteria":["Given a refund, when it is audited, then it is logged"],
                  "acceptance":{"by":"automatic"}},
                 {"id":"ASK-002","type":"ask_requirement","title":"Cards","request":"Cards are charged.","derived":[],
                  "decomposition":{"confirmed":true,"ready":true}},
                 {"id":"ASK-003","type":"ask_requirement","title":"Notes","request":"Notes are kept.","derived":[],
                  "decomposition":{"confirmed":true,"ready":false}}]}
                """);
        FakeSpecServer server = server("petstore-factory");
        CheckoutSessions sessions = sessions();
        BoardView board = requested("Refunds are audited.");
        recorded("petstore-factory ASK-001\npetstore-factory ASK-002\npetstore-factory ASK-003\npetstore-factory ASK-404");

        assertThat(sessions.unconfirmed(board)).contains("""
                petstore-factory:
                ASK-001 in requirements/requirements.json: Refunds are audited.
                REQ-001 Audited refund (requirements/requirements.json, accepted by automatic)
                  As an auditor, I want refunds audited, so that the ledger holds.
                  - Given a refund, when it is audited, then it is logged
                Proposal 2 Refund limit is rejected: it repeats REQ-001

                petstore-factory:
                ASK-003 in requirements/requirements.json: Notes are kept.""");
        assertThat(sessions.confirm(board)).contains("petstore-factory ASK-001 is not ready: proposal 2 is rejected");
        SpecDocument after = SpecDocument.load(catalog(checkout));
        assertThat(after.confirmed("ASK-003") && after.ready("ASK-003")).isTrue();
        assertThat(after.confirmed("ASK-001")).isTrue();
        assertThat(after.ready("ASK-001")).isFalse();

        server.refuse("requirement_decide", "the catalog changed while it was read");
        assertThat(sessions.confirm(board)).contains("petstore-factory ASK-001: the catalog changed while it was read");

        CheckoutSessions down = sessions(AgentObserver.none(), SpecDocument.MAX_PER_FILE,
                SpecSessions.opening(root -> null, true));
        assertThat(down.confirm(board)).contains("petstore-factory ASK-001: its spec server did not start");

        Files.writeString(catalog(checkout), "[]");
        assertThatThrownBy(() -> sessions.unconfirmed(board)).isInstanceOf(UncheckedIOException.class)
                .hasMessage("Could not read the requirements catalog in " + checkout);
    }

    @Test
    void theCriteriaPostedAreThoseOfTheRequirementsTheStepAddedOrRewordedInAnyFile() throws Exception {
        Path checkout = checkout("petstore-factory");
        Path catalog = catalog(checkout);
        Files.createDirectories(catalog.getParent());
        Files.writeString(checkout.resolve("pom.xml"), "<project/>");
        Files.writeString(catalog, refunds("", "1"));
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), this.sandbox.toString());
        BoardView board = board("Use " + URL);

        assertThat(sessions.criteria(board)).as("nothing is checked out yet").isEmpty();
        assertThat(sessions.existing(board)).isEmpty();
        assertThat(sessions.prepare(board)).isEmpty();
        assertThat(sessions.criteria(board)).as("the catalog is as the step found it").isEmpty();
        assertThat(sessions.existing(board)).extracting(SpecDocument.Entry::id, SpecDocument.Entry::title,
                SpecDocument.Entry::file).containsExactly(tuple("ASK-001", "Refunds are audited", ROOT),
                        tuple("REQ-001", "Refunds", ROOT), tuple("REQ-002", "Ledger", ROOT));

        // What the spec server writes for this pass, in its own files: a reworded criterion in the
        // root and a new requirement in an included area file.
        Files.writeString(catalog, refunds("\"includes\":[\"checkout/card-payment.json\"],", "3"));
        Files.createDirectories(catalog.resolveSibling("checkout"));
        Files.writeString(catalog.resolveSibling("checkout").resolve("card-payment.json"), """
                {"requirements":[
                 {"id":"ASK-002","type":"ask_requirement","title":"Cards are charged","request":"Cards are charged.",
                  "derived":["REQ-003"]},
                 {"id":"REQ-003","title":"Card charge","parent":"ASK-002",
                  "story":"As a shopper, I want my card charged, so that the order is paid.",
                  "acceptanceCriteria":["Given a card, when it is charged, then the result is 1",
                   "Given an empty card, when it is charged, then it is refused"]}]}
                """);

        assertThat(sessions.prepare(board)).as("a rerun keeps what the step began with").isEmpty();
        assertThat(sessions.existing(board)).extracting(SpecDocument.Entry::id)
                .containsExactly("ASK-001", "REQ-001", "REQ-002");
        assertThat(sessions.criteria(board)).containsExactly(
                "AC-1: Given a refund, when it is audited, then the result is 3",
                "AC-2: Given an empty refund, when it is audited, then it is refused",
                "AC-5: Given a card, when it is charged, then the result is 1",
                "AC-6: Given an empty card, when it is charged, then it is refused");
    }

    @Test
    void aCatalogThatCannotBeReadWhenTheStepBeginsIsNotedOnceItCanBe() throws Exception {
        Path catalog = catalog(checkout("petstore-factory"));
        Files.createDirectories(catalog.getParent());
        Files.writeString(catalog, "[]");
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), this.sandbox.toString());

        assertThat(sessions.prepare(board("Use " + URL))).isEmpty();
        assertThat(sessions.existing(board("Use " + URL))).isEmpty();

        Files.writeString(catalog, """
                {"requirements":[{"id":"ASK-001","type":"ask_requirement","title":"Refunds are audited",
                 "request":"Refunds are audited.","derived":[]}]}
                """);
        assertThat(sessions.prepare(board("Use " + URL))).isEmpty();
        assertThat(sessions.existing(board("Use " + URL))).extracting(SpecDocument.Entry::id).containsExactly("ASK-001");
    }

    @Test
    void withMoreThanOneCheckoutEachRequirementAlreadyThereNamesItsRepository() throws Exception {
        for (String name : List.of("petstore-factory", "widget")) {
            Path catalog = catalog(checkout(name));
            Files.createDirectories(catalog.getParent());
            Files.writeString(catalog, "{\"requirements\":[{\"id\":\"ASK-001\",\"type\":\"ask_requirement\","
                    + "\"request\":\"Refunds are audited in " + name + ".\",\"derived\":[]}]}");
        }
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), this.sandbox.toString());
        BoardView board = board("Use " + URL + " and " + WIDGET);

        assertThat(sessions.prepare(board)).isEmpty();
        assertThat(sessions.existing(board)).extracting(SpecDocument.Entry::id, SpecDocument.Entry::file)
                .containsExactly(tuple("ASK-001", "petstore-factory/" + ROOT), tuple("ASK-001", "widget/" + ROOT));
    }

    @Test
    void aCheckoutWhoseRequirementsPathIsAFileCannotBeGivenACatalog() throws Exception {
        Path checkout = checkout("petstore-factory");
        Files.createDirectories(checkout);
        Files.writeString(checkout.resolve("requirements"), "not a folder");
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), this.sandbox.toString(),
                specSessions());

        assertThatThrownBy(() -> sessions.prepare(board("Use " + URL))).isInstanceOf(IllegalStateException.class)
                .hasMessage("Could not write the empty catalog in " + checkout);
    }

    @Test
    void aFileLimitBelowOneIsRefused() {
        assertThatThrownBy(() -> new CheckoutSessions(List.of(), "target/agent-sandbox", SpecMemory.none(), null,
                ArchitectureMemory.none(), new RecordingAgentObserver(), 0, SpecSessions.none()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("factory.catalog.max-per-file has to be at least 1.");
    }

    @Test
    @SuppressWarnings("unchecked")
    void theSpringListBeanIsTheGitClientAndEachCloneIsCountedUnderItsStep() throws Exception {
        McpSyncClient git = gitThatClones();
        ObjectProvider<List<McpSyncClient>> provider = mock(ObjectProvider.class);
        when(provider.orderedStream()).thenAnswer(invocation -> java.util.stream.Stream.of(List.of(git), null));
        RecordingAgentObserver observer = new RecordingAgentObserver();
        ObjectProvider<AgentObserver> observers = mock(ObjectProvider.class);
        when(observers.orderedStream()).thenAnswer(invocation -> java.util.stream.Stream.of(observer));
        InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();
        CheckoutSessions sessions = new CheckoutSessions(provider, this.sandbox.toString(), 20, propositions,
                new MemoryAdmissionService(propositions, new GateAdmissionPolicy(LongTermSettings.defaults()), new InMemoryContextLocks()),
                Clock.systemUTC(), new InMemoryMemoryStore(Clock.systemUTC()), observers, specSessions(),
                new ClasspathAgentPackLoader(new DefaultResourceLoader()));

        assertThat(sessions.open(board("Use " + URL))).isEmpty();
        assertThat(sessions.prepare(board("Use " + URL))).isEmpty();
        assertThat(sessions.forAgent(AgentId.REQUIREMENTS_CATALOG, WORK)).extracting(tool -> tool.getToolDefinition()
                .name()).containsExactly("list_requirements", "get_requirement", "validate_spec", "refine_requirement");
        assertThat(observer.mcpCalls()).containsExactly("architecture.survey/clone_repository/traced",
                "requirements.catalog/clone_repository/traced", "requirements.catalog/requirement_create/traced");
        assertThat(observer.mcpTimes()).isEqualTo(observer.mcpCalls());
    }

    @Test
    void aChangedCatalogIsAClarificationAndTheSpecServerIsNotStartedAgain() throws Exception {
        Path sandbox = Files.createTempDirectory("drift-sandbox");
        Path checkout = sandbox.resolve(WORK.value()).resolve("petstore-factory");
        Files.createDirectories(checkout.resolve("requirements"));
        Path catalog = checkout.resolve("requirements").resolve("requirements.json");
        Files.writeString(catalog, "{\"requirements\":[{\"acceptanceCriteria\":[\"the name is replaced\"]}]}");
        Process init = new ProcessBuilder("git", "init").directory(checkout.toFile()).start();
        assertThat(init.waitFor()).isZero();
        InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();
        SpecMemory recorded = new SpecMemory(propositions, new MemoryAdmissionService(propositions,
                new GateAdmissionPolicy(LongTermSettings.defaults()), new InMemoryContextLocks()), Clock.systemUTC());
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), sandbox.toString(), recorded);

        assertThat(sessions.prepare(board("Use " + URL))).isEmpty();
        assertThat(sessions.criteria(board("Use " + URL))).as("the catalog is as the step found it").isEmpty();
        sessions.remember(board("Use " + URL));

        Files.writeString(catalog, "{\"requirements\":[]}");
        CheckoutSessions again = new CheckoutSessions(List.of(gitThatClones()), sandbox.toString(), recorded);
        assertThat(again.prepare(board("Use " + URL)).orElseThrow()).contains("no longer matches")
                .contains("branch: factory/" + WORK.value());
    }

    @Test
    void aChangeToAnIncludedCatalogFileIsAlsoAClarification() throws Exception {
        Path sandbox = Files.createTempDirectory("drift-tree");
        Path checkout = sandbox.resolve(WORK.value()).resolve("petstore-factory");
        Path area = checkout.resolve("requirements").resolve("checkout").resolve("card-payment.json");
        Files.createDirectories(area.getParent());
        Files.writeString(checkout.resolve("requirements").resolve("requirements.json"),
                "{\"includes\":[\"checkout/card-payment.json\"],\"requirements\":[]}");
        Files.writeString(area, "{\"requirements\":[{\"acceptanceCriteria\":[\"the card is charged\"]}]}");
        Process init = new ProcessBuilder("git", "init").directory(checkout.toFile()).start();
        assertThat(init.waitFor()).isZero();
        InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();
        SpecMemory recorded = new SpecMemory(propositions, new MemoryAdmissionService(propositions,
                new GateAdmissionPolicy(LongTermSettings.defaults()), new InMemoryContextLocks()), Clock.systemUTC());
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), sandbox.toString(), recorded);

        assertThat(sessions.prepare(board("Use " + URL))).isEmpty();
        sessions.remember(board("Use " + URL));
        CheckoutSessions same = new CheckoutSessions(List.of(gitThatClones()), sandbox.toString(), recorded);
        assertThat(same.prepare(board("Use " + URL))).as("every file is as it was pinned").isEmpty();

        Files.writeString(area, "{\"requirements\":[{\"acceptanceCriteria\":[\"the card is charged twice\"]}]}");
        CheckoutSessions again = new CheckoutSessions(List.of(gitThatClones()), sandbox.toString(), recorded);
        assertThat(again.prepare(board("Use " + URL)).orElseThrow()).contains("no longer matches");
    }

    @Test
    void openingForTheSurveyDoesNotCompareTheCatalog() throws Exception {
        Path sandbox = Files.createTempDirectory("survey-open");
        Path checkout = sandbox.resolve(WORK.value()).resolve("petstore-factory");
        Files.createDirectories(checkout.resolve("requirements"));
        Path catalog = checkout.resolve("requirements").resolve("requirements.json");
        Files.writeString(catalog, "{\"requirements\":[{\"acceptanceCriteria\":[\"the name is replaced\"]}]}");
        Process init = new ProcessBuilder("git", "init").directory(checkout.toFile()).start();
        assertThat(init.waitFor()).isZero();
        InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();
        SpecMemory recorded = new SpecMemory(propositions, new MemoryAdmissionService(propositions,
                new GateAdmissionPolicy(LongTermSettings.defaults()), new InMemoryContextLocks()), Clock.systemUTC());
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), sandbox.toString(), recorded);
        sessions.prepare(board("Use " + URL));
        sessions.remember(board("Use " + URL));
        Files.writeString(catalog, "{\"requirements\":[]}");
        CheckoutSessions again = new CheckoutSessions(List.of(gitThatClones()), sandbox.toString(), recorded);

        assertThat(again.open(board("Use " + URL))).isEmpty();
        assertThat(again.prepare(board("Use " + URL)).orElseThrow()).contains("no longer matches");
    }

    @Test
    void theSurveyReadsTheCheckoutAndOneArea() throws Exception {
        Path sandbox = Files.createTempDirectory("survey-checkout");
        Path checkout = sandbox.resolve(WORK.value()).resolve("petstore-factory");
        Files.createDirectories(checkout);
        Files.writeString(checkout.resolve("Bill.java"), "public record Bill(String id) {}");
        InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();
        ArchitectureMemory architectures = new ArchitectureMemory(propositions,
                new MemoryAdmissionService(propositions, new GateAdmissionPolicy(LongTermSettings.defaults()), new InMemoryContextLocks()), Clock.systemUTC());
        InMemoryMemoryStore directory = new InMemoryMemoryStore(Clock.systemUTC());
        new SessionIndex(directory).bind("CL:01", WORK);
        CheckoutSessions sessions = new CheckoutSessions(List.of(), sandbox.toString(), SpecMemory.none(), directory,
                architectures);
        BoardView board = board("Use " + URL);

        assertThat(sessions.surveyed(board)).isEmpty();
        assertThat(sessions.surveyInput(board).orElseThrow()).contains(URL).contains("root");
        assertThat(sessions.acceptSurvey(board, "a shop").narrative()).contains("a shop").contains("client: CL:01");
        InMemoryMemoryStore unbound = new InMemoryMemoryStore(Clock.systemUTC());
        CheckoutSessions unnamed = new CheckoutSessions(List.of(), sandbox.toString(), SpecMemory.none(), unbound,
                architectures);
        assertThat(unnamed.acceptSurvey(board, "a shop").narrative()).doesNotContain("client:");
        CheckoutSessions withoutDirectory = new CheckoutSessions(List.of(), sandbox.toString(), SpecMemory.none(), null,
                architectures);
        assertThat(withoutDirectory.acceptSurvey(board, "a shop").narrative()).doesNotContain("client:");
        assertThat(sessions.surveyed(board).orElseThrow().narrative()).contains("a shop");
        assertThat(sessions.architectureArea(board, URL, "root")).contains("Bill");
        assertThat(sessions.architectureArea(board, URL, null)).contains("There is no area");
        assertThat(sessions.architectureArea(board, "not a url", "root")).contains("not a repository");
        assertThat(sessions.architectureArea(board, null, null)).contains("not a repository");
    }

    @Test
    void aRefusedCloneBecomesTheClarification() {
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatThrows(new IllegalStateException((String) null))),
                "target/agent-sandbox");

        assertThat(sessions.prepare(board("Use " + URL))).contains("The repository could not be checked out.");
    }

    @Test
    void aCloneFailureKeepsTheServersMessage() {
        CheckoutSessions sessions = new CheckoutSessions(
                List.of(gitThatThrows(new IllegalArgumentException("The repository is not public."))),
                "target/agent-sandbox");

        assertThat(sessions.prepare(board("Use " + URL))).contains("The repository is not public.");
    }

    @Test
    void anApiUrlInTheStoryIsNotCheckedOutWhenTheAnswerNamesTheRepository() {
        McpSyncClient git = gitThatClones();
        CheckoutSessions sessions = new CheckoutSessions(List.of(git), "target/agent-sandbox");
        InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        memory.append(WORK, memory.head(WORK), Producer.source("requirements-fetcher"), List.of(JsonFixtures.codec()
                .entry(MemoryId.REQUIREMENTS, "A joke from https://api.chucknorris.io/jokes/random.")));
        memory.append(WORK, memory.head(WORK), Producer.human(), List.of(JsonFixtures.codec()
                .entry(MemoryId.PRIOR_QA, "https://github.com/davidparry/petstore-factory.git")));
        BoardView board = new BoardView(memory, JsonFixtures.codec(), WORK);

        assertThat(sessions.prepare(board)).isEmpty();

        ArgumentCaptor<CallToolRequest> calls = ArgumentCaptor.forClass(CallToolRequest.class);
        verify(git, times(1)).callTool(calls.capture());
        assertThat(calls.getValue().arguments()).containsEntry("url", URL);
        assertThat(memory.history(WORK).getFirst().payload()).contains("https://api.chucknorris.io/jokes/random");
    }

    @Test
    void eachCheckoutGetsItsOwnAskAndItsOwnSpecTools() throws Exception {
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), this.sandbox.toString(),
                specSessions());
        BoardView board = board("Use " + URL + " and " + WIDGET);

        assertThat(sessions.prepare(board)).isEmpty();
        assertThat(sessions.prepare(board)).isEmpty();
        assertThat(sessions.forAgent(AgentId.READINESS, WORK))
                .as("the judge is given no spec tools").isEmpty();
        assertThat(sessions.forAgent(AgentId.DESIGN_COMPONENTS, WORK)).isNotEmpty();
        List<ToolCallback> tools = sessions.forAgent(AgentId.REQUIREMENTS_CATALOG, WORK);
        assertThat(tools).extracting(tool -> tool.getToolDefinition().name())
                .contains("petstore-factory_list_requirements", "widget_list_requirements",
                        "petstore-factory_validate_spec")
                .doesNotContain("petstore-factory_requirement_create", "widget_requirement_create",
                        "petstore-factory_requirement_ask", "widget_run_tests");
        for (String name : List.of("petstore-factory", "widget")) {
            assertThat(SpecDocument.load(catalog(checkout(name))).entries()).extracting(SpecDocument.Entry::id)
                    .as(name).containsExactly("ASK-001");
        }
    }

    @Test
    void aCheckoutWithNoCatalogIsGivenAnEmptyOneForItsSpecServer() throws Exception {
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), this.sandbox.toString(),
                specSessions());

        assertThat(sessions.prepare(board("Use " + URL))).isEmpty();
        Path catalog = catalog(checkout("petstore-factory"));
        assertThat(Files.readString(catalog)).contains("\"project\":\"petstore-factory\"");
        assertThat(SpecDocument.load(catalog).emptyAsk("Use " + URL)).as("the request, recorded by the server")
                .contains("ASK-001");
    }

    @Test
    void aLaterSessionOnARepositoryWithoutACatalogIsNotTakenForDrift() throws Exception {
        Path sandbox = Files.createTempDirectory("later-session");
        Path first = sandbox.resolve(WORK.value()).resolve("petstore-factory");
        Files.createDirectories(first);
        assertThat(new ProcessBuilder("git", "init").directory(first.toFile()).start().waitFor()).isZero();
        InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();
        SpecMemory recorded = new SpecMemory(propositions, new MemoryAdmissionService(propositions,
                new GateAdmissionPolicy(LongTermSettings.defaults()), new InMemoryContextLocks()), Clock.systemUTC());
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), sandbox.toString(), recorded);
        assertThat(sessions.prepare(board("Use " + URL))).isEmpty();
        Files.writeString(first.resolve("requirements").resolve("requirements.json"),
                "{\"project\":\"petstore-factory\",\"requirements\":[{\"acceptanceCriteria\":[\"the name is replaced\"]}]}");
        sessions.remember(board("Use " + URL));

        WorkId later = new WorkId("5f295c36-b7bc-4454-bf7b-ad897762f2f8");
        Path second = sandbox.resolve(later.value()).resolve("petstore-factory");
        Files.createDirectories(second);
        assertThat(new ProcessBuilder("git", "init").directory(second.toFile()).start().waitFor()).isZero();
        CheckoutSessions again = new CheckoutSessions(List.of(gitThatClones()), sandbox.toString(), recorded);

        assertThat(again.open(board(later, "Use " + URL))).isEmpty();
        assertThat(again.prepare(board(later, "Use " + URL))).as("a fresh checkout that holds no catalog").isEmpty();
    }

    @Test
    void aCatalogWithoutTheSpecServerJarIsBlockedWithWhereItWasLookedFor() {
        try (SpecSessions spec = SpecSessions.start(new SpecJar("classpath:spec/no-such-server.jar"),
                Duration.ofMinutes(10))) {
            CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), this.sandbox.toString(), spec);

            assertThat(sessions.prepare(board("Use " + URL))).contains("The spec MCP server jar"
                    + " classpath:spec/no-such-server.jar is not there: build factory-app, which bundles"
                    + " factory-spec-mcp, or set factory.spec.jar (SPEC_MCP_JAR) to the jar.");
            assertThat(sessions.forAgent(AgentId.REQUIREMENTS_CATALOG, WORK)).isEmpty();
        }
    }

    @Test
    void aServerClosedWhileTheStepRanIsStartedAgainToWriteAndOneThatCannotStartFailsTheAttempt() {
        AtomicLong clock = new AtomicLong();
        AtomicBoolean up = new AtomicBoolean(true);
        SpecSessions spec = SpecSessions.idling(root -> {
            if (!up.get()) {
                throw new IllegalStateException("The spec MCP server did not start from server.jar.");
            }
            return this.servers.computeIfAbsent(root, FakeSpecServer::new).client();
        }, Duration.ofMinutes(10), clock::get);
        CheckoutSessions sessions = sessions(AgentObserver.none(), SpecDocument.MAX_PER_FILE, spec);
        BoardView board = requested("Refunds are audited.");
        Path checkout = checkout("petstore-factory");

        assertThat(sessions.prepare(board)).isEmpty();
        clock.addAndGet(Duration.ofMinutes(10).toNanos());
        spec.sweep();
        assertThat(sessions.write(board, draft(REFUND))).containsExactly("petstore-factory ASK-001");
        verify(this.servers.get(checkout).client()).closeGracefully();

        assertThat(sessions.prepare(board)).isEmpty();
        up.set(false);
        clock.addAndGet(Duration.ofMinutes(10).toNanos());
        spec.sweep();
        assertThatThrownBy(() -> sessions.write(board, draft(NOTE))).isInstanceOfSatisfying(StepFailureException.class,
                failure -> assertThat(failure.failure().detail()).isEqualTo("the spec server refused what the attempt"
                        + " wrote in petstore-factory: The spec MCP server did not start from server.jar."));
        assertThat(sessions.write(board, draft(NOTE))).as("the failed attempt is forgotten").isEmpty();
    }

    @Test
    void aSessionIdChecksTheRepositoryOutUnderTheSandboxAndAParentSegmentIsRefused() {
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), this.sandbox.toString(),
                specSessions());

        assertThat(sessions.prepare(board("Use " + URL))).isEmpty();
        assertThat(sessions.forAgent(AgentId.REQUIREMENTS_CATALOG, WORK)).isNotEmpty();

        McpSyncClient git = gitThatClones();
        when(git.callTool(any(CallToolRequest.class))).thenThrow(new IllegalStateException("cloned"));
        CheckoutSessions refused = new CheckoutSessions(List.of(git), this.sandbox.toString());

        assertThat(refused.prepare(board(new WorkId("."), "Use " + URL)))
                .contains("The session id has to be one path segment.");
        assertThat(refused.prepare(board(new WorkId(".."), "Use " + URL)))
                .contains("The session id has to be one path segment.");
        assertThat(refused.prepare(board(new WorkId("a/b"), "Use " + URL)))
                .contains("The session id has to be one path segment.");
        assertThat(refused.prepare(board(new WorkId("a\\b"), "Use " + URL)))
                .contains("The session id has to be one path segment.");
    }

    @Test
    void aCheckoutThatFailsWithoutSayingWhyStillAsksTheQuestion() throws Exception {
        Path sandbox = Files.createTempDirectory("factory-sandbox");
        McpSyncClient silentGit = gitThatClones();
        when(silentGit.callTool(any(CallToolRequest.class))).thenThrow(new IllegalStateException());
        McpSyncClient blankGit = gitThatClones();
        when(blankGit.callTool(any(CallToolRequest.class))).thenThrow(new IllegalStateException("   "));

        assertThat(new CheckoutSessions(List.of(silentGit), sandbox.toString()).prepare(board("Use " + URL)))
                .contains("The repository could not be checked out.");
        assertThat(new CheckoutSessions(List.of(blankGit), sandbox.toString()).prepare(board("Use " + URL)))
                .as("a message of only spaces says no more than none").contains("The repository could not be checked out.");
    }

    @Test
    void aSandboxThatCannotBeCreatedFailsBeforeTheModelAndBeforeAnyClone() throws Exception {
        Path created = Files.createTempDirectory("sandbox-parent").resolve("agent-sandbox");
        CheckoutSessions made = new CheckoutSessions(List.of(), created.toString());
        assertThat(made.prepare(board("No repository here."))).isEmpty();
        assertThat(created).isDirectory();

        Path file = Files.createTempFile("sandbox", ".txt");
        CheckoutSessions fileSandbox = new CheckoutSessions(List.of(gitThatClones()), file.toString());
        assertThatThrownBy(() -> fileSandbox.prepare(board("Use " + URL))).isInstanceOfSatisfying(
                StepFailureException.class, failure -> {
                    assertThat(failure.failure().reason()).isEqualTo(ReasonCode.SANDBOX_UNAVAILABLE.code());
                    assertThat(failure.failure().detail()).contains(file.toString());
                });

        Path blocked = file.resolve("child");
        CheckoutSessions nested = new CheckoutSessions(List.of(), blocked.toString());
        assertThatThrownBy(() -> nested.prepare(board("No repository here."))).isInstanceOf(StepFailureException.class);

        Path directory = Files.createTempDirectory("factory-locked");
        Set<PosixFilePermission> writable = Files.getPosixFilePermissions(directory);
        Files.setPosixFilePermissions(directory, Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_EXECUTE));
        try {
            CheckoutSessions locked = new CheckoutSessions(List.of(), directory.toString());
            assertThatThrownBy(() -> locked.prepare(board("No repository here."))).isInstanceOfSatisfying(
                    StepFailureException.class,
                    failure -> assertThat(failure.failure().detail()).contains(directory.toString()));
        }
        finally {
            Files.setPosixFilePermissions(directory, writable);
        }
    }

    @Test
    void aClientIdChecksOutTheProjectsTheClientServerReturns() throws Exception {
        InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        new SessionIndex(memory).bind("CL:01", WORK);
        memory.append(WORK, memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(JsonFixtures.codec().entry(MemoryId.REQUIREMENTS,
                        "A joke from https://api.chucknorris.io/jokes/random.")));
        BoardView board = new BoardView(memory, JsonFixtures.codec(), WORK);
        McpSyncClient down = mock(McpSyncClient.class);
        when(down.listTools()).thenThrow(new IllegalStateException("down"));
        McpSyncClient client = mock(McpSyncClient.class);
        when(client.listTools()).thenReturn(new ListToolsResult(List.of(Tool.builder("repositories_for_client")
                .description("projects").inputSchema(Map.of("type", "object")).build()), null));
        when(client.callTool(any(CallToolRequest.class))).thenReturn(new CallToolResult(
                List.of(new TextContent(URL + "\nhttps://github.com/davidparry/billing")), false, null, Map.of()));
        McpSyncClient git = gitThatClones();
        Path sandbox = Files.createTempDirectory("factory-sandbox");
        CheckoutSessions sessions = new CheckoutSessions(List.of(down, client, git), sandbox.toString(),
                SpecMemory.none(), memory);

        assertThat(sessions.projects(board)).extracting(found -> found.url()).containsExactly(URL,
                "https://github.com/davidparry/billing");
        assertThat(sessions.prepare(board)).isEmpty();
        ArgumentCaptor<CallToolRequest> clones = ArgumentCaptor.forClass(CallToolRequest.class);
        verify(git, times(2)).callTool(clones.capture());
        assertThat(clones.getAllValues()).extracting(call -> call.arguments().get("url")).containsExactly(URL,
                "https://github.com/davidparry/billing");
        assertThatThrownBy(() -> sessions.projects(null)).isInstanceOf(NullPointerException.class);

        when(client.callTool(any(CallToolRequest.class))).thenThrow(new IllegalStateException("down"));
        assertThat(sessions.projects(board)).isEmpty();

        InMemoryMemoryStore unbound = new InMemoryMemoryStore(Clock.systemUTC());
        new SessionIndex(unbound).record(WORK);
        BoardView named = new BoardView(unbound, JsonFixtures.codec(), WORK);
        unbound.append(WORK, unbound.head(WORK), Producer.source("requirements-fetcher"),
                List.of(JsonFixtures.codec().entry(MemoryId.REQUIREMENTS, "Use " + URL)));
        CheckoutSessions fallback = new CheckoutSessions(List.of(git), sandbox.toString(), SpecMemory.none(), unbound);
        assertThat(fallback.projects(named)).isEmpty();
        assertThat(fallback.prepare(named)).isEmpty();

        InMemoryMemoryStore mapped = new InMemoryMemoryStore(Clock.systemUTC());
        new SessionIndex(mapped).bind("CL:01", WORK);
        BoardView waiting = new BoardView(mapped, JsonFixtures.codec(), WORK);
        mapped.append(WORK, mapped.head(WORK), Producer.source("requirements-fetcher"),
                List.of(JsonFixtures.codec().entry(MemoryId.REQUIREMENTS, "Use " + URL)));
        McpSyncClient broken = mock(McpSyncClient.class);
        when(broken.listTools()).thenThrow(new IllegalStateException("down"));
        CheckoutSessions unavailable = new CheckoutSessions(List.of(broken, git), sandbox.toString(), SpecMemory.none(),
                mapped);
        assertThat(unavailable.projects(waiting)).isEmpty();
        assertThat(unavailable.prepare(waiting)).isEmpty();
    }

    @Test
    void eachProjectLookupIsCountedUnderTheStepThatAskedAndAnErrorReplyNamesNoProject() throws Exception {
        InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        new SessionIndex(memory).bind("CL:01", WORK);
        BoardView board = new BoardView(memory, JsonFixtures.codec(), WORK);
        McpSyncClient client = mock(McpSyncClient.class);
        when(client.listTools()).thenReturn(new ListToolsResult(List.of(Tool.builder("repositories_for_client")
                .description("projects").inputSchema(Map.of("type", "object")).build()), null));
        when(client.callTool(any(CallToolRequest.class))).thenReturn(
                new CallToolResult(List.of(new TextContent(URL)), false, null, Map.of()),
                new CallToolResult(List.of(new TextContent("CL:01 may not read " + URL)), true, null, Map.of()));
        RecordingAgentObserver observer = new RecordingAgentObserver();
        CheckoutSessions sessions = new CheckoutSessions(List.of(client),
                Files.createTempDirectory("factory-sandbox").toString(), SpecMemory.none(), memory,
                ArchitectureMemory.none(), observer);

        assertThat(sessions.projects(board)).extracting(found -> found.url()).containsExactly(URL);
        assertThat(sessions.projects(board)).as("an error names no project, whatever its text says").isEmpty();
        assertThat(sessions.surveyed(board)).isEmpty();
        sessions.remember(board);

        assertThat(observer.mcpCalls()).containsExactly("readiness/repositories_for_client/traced",
                "readiness/repositories_for_client/failed", "architecture.survey/repositories_for_client/failed",
                "requirements.catalog/repositories_for_client/failed");
        assertThat(observer.mcpTimes()).isEqualTo(observer.mcpCalls());
    }

    /** The petstore catalog with its refund ask, opened by {@code head}, the first criterion's result {@code result}. */
    private static String refunds(String head, String result) {
        return """
                {"project":"petstore-factory",%s"requirements":[
                 {"id":"ASK-001","type":"ask_requirement","title":"Refunds are audited","request":"Refunds are audited.",
                  "derived":["REQ-001","REQ-002"]},
                 {"id":"REQ-001","title":"Refunds","parent":"ASK-001",
                  "story":"As an auditor, I want the refund recorded, so that the ledger stays correct.",
                  "acceptanceCriteria":["Given a refund, when it is audited, then the result is %s",
                   "Given an empty refund, when it is audited, then it is refused"]},
                 {"id":"REQ-002","title":"Ledger","parent":"ASK-001",
                  "story":"As an auditor, I want the ledger closed, so that the month is final.",
                  "acceptanceCriteria":["Given a month, when it is closed, then the result is 2",
                   "Given an empty month, when it is closed, then it is refused"]}]}
                """.formatted(head, result);
    }

    private CheckoutSessions sessions() {
        return sessions(AgentObserver.none(), SpecDocument.MAX_PER_FILE, specSessions(this.servers));
    }

    private CheckoutSessions sessions(AgentObserver observer, int maxPerFile, SpecSessions spec) {
        return new CheckoutSessions(List.of(gitThatClones()), this.sandbox.toString(), SpecMemory.none(), null,
                ArchitectureMemory.none(), observer, maxPerFile, spec);
    }

    /** Spec sessions whose server on each checkout is a {@link FakeSpecServer}, kept in {@code servers}. */
    private static SpecSessions specSessions(Map<Path, FakeSpecServer> servers) {
        return SpecSessions.opening(root -> servers.computeIfAbsent(root, FakeSpecServer::new).client(), true);
    }

    private static SpecSessions specSessions() {
        return specSessions(new ConcurrentHashMap<>());
    }

    private FakeSpecServer server(String repository) {
        return this.servers.computeIfAbsent(checkout(repository), FakeSpecServer::new);
    }

    private Path checkout(String repository) {
        return this.sandbox.resolve(WORK.value()).resolve(repository);
    }

    private static Path catalog(Path checkout) {
        return checkout.resolve("requirements").resolve("requirements.json");
    }

    /** A board whose request is {@code request}, with the repository named in a person's answer. */
    private BoardView requested(String request) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("requirements-fetcher"),
                List.of(JsonFixtures.codec().entry(MemoryId.REQUIREMENTS, request)));
        this.memory.append(WORK, this.memory.head(WORK), Producer.human(),
                List.of(JsonFixtures.codec().entry(MemoryId.PRIOR_QA, URL)));
        return new BoardView(this.memory, JsonFixtures.codec(), WORK);
    }

    /** Records on the board the asks the catalog step wrote, as a successful attempt does. */
    private void recorded(String asks) {
        this.memory.append(WORK, this.memory.head(WORK), Producer.source("run-coordinator"),
                List.of(JsonFixtures.codec().entry(MemoryId.ASKS, asks)));
    }

    private static CatalogDraft draft(String... criteria) {
        List<CatalogDraft.Criterion> drafted = new ArrayList<>();
        for (String criterion : criteria) {
            drafted.add(new CatalogDraft.Criterion("AC-" + (drafted.size() + 1), criterion));
        }
        return new CatalogDraft(drafted);
    }

    static McpSyncClient gitThatClones() {
        McpSyncClient git = mock(McpSyncClient.class);
        when(git.listTools()).thenReturn(new ListToolsResult(List.of(Tool.builder("clone_repository").description("clone")
                .inputSchema(Map.of("type", "object")).build()), null));
        when(git.callTool(any(CallToolRequest.class))).thenReturn(new CallToolResult(List.of(new TextContent("checked out")),
                false, null, Map.of()));
        return git;
    }

    private static McpSyncClient gitThatThrows(RuntimeException failure) {
        McpSyncClient git = gitThatClones();
        when(git.callTool(any(CallToolRequest.class))).thenThrow(failure);
        return git;
    }

    private static BoardView board(String requirements) {
        return board(WORK, requirements);
    }

    private static BoardView board(WorkId work, String requirements) {
        InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());
        memory.append(work, memory.head(work), Producer.source("requirements-fetcher"),
                List.of(JsonFixtures.codec().entry(MemoryId.REQUIREMENTS, requirements)));
        return new BoardView(memory, JsonFixtures.codec(), work);
    }
}
