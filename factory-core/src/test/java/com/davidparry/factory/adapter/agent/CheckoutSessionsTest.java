package com.davidparry.factory.adapter.agent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import com.davidparry.factory.adapter.memory.InMemoryContextLocks;
import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.InMemoryPropositionRepository;
import com.davidparry.factory.adapter.readiness.ArchitectureMemory;
import com.davidparry.factory.adapter.readiness.SpecMemory;
import com.davidparry.factory.domain.longterm.AdmissionGates;
import com.davidparry.factory.domain.longterm.LongTermSettings;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.SessionIndex;
import com.davidparry.factory.testsupport.JsonFixtures;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.ListToolsResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.Tool;

import org.springframework.ai.tool.ToolCallback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CheckoutSessionsTest {

    private static final WorkId WORK = new WorkId("01b424cf-80d2-4375-ba77-872b87393d5d");

    private static final String URL = "https://github.com/davidparry/petstore-factory";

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
    }

    @Test
    void anEmptyClientListWithAUrlOnTheBoardIsAClarification() {
        McpSyncClient down = mock(McpSyncClient.class);
        when(down.listTools()).thenThrow(new IllegalStateException("down"));
        McpSyncClient other = mock(McpSyncClient.class);
        when(other.listTools()).thenReturn(new ListToolsResult(List.of(Tool.builder("lookup").description("x")
                .inputSchema(Map.of("type", "object")).build()), null));
        CheckoutSessions sessions = new CheckoutSessions(List.of(down, other), "target/agent-sandbox");

        assertThat(sessions.open(board("Use " + URL))).contains("The git server is not configured.");
        assertThat(sessions.prepare(board("Use " + URL))).contains("The git server is not configured.");
        assertThat(sessions.prepare(board("Use " + URL))).contains("The git server is not configured.");

        CheckoutSessions found = new CheckoutSessions(List.of(down, other, gitThatClones()), "target/agent-sandbox");
        assertThat(found.prepare(board("Use " + URL))).isEmpty();
        assertThat(found.forAgent(AgentId.REQUIREMENTS_CATALOG, WORK)).isNotEmpty();
    }

    @Test
    void aCatalogReplyIsWrittenIntoTheCheckout() throws Exception {
        Path sandbox = Files.createTempDirectory("capture-sandbox");
        Path checkout = sandbox.resolve(WORK.value()).resolve("petstore-factory");
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), sandbox.toString());
        CatalogDraft draft = new CatalogDraft(List.of(new CatalogDraft.Criterion("REQ-001", """
                As a user, I want to provide a name so that the system validates it is not empty.
                Given a name is provided, when the system checks the name, then it returns the name.
                Given an empty name is provided, when the system checks the name, then it returns an error message "Name is required".
                """)));

        sessions.capture(board("Use " + URL), null);
        sessions.capture(board("Use " + URL), new CatalogDraft(List.of()));
        sessions.capture(board("Use " + URL), draft);
        Path catalog = checkout.resolve("requirements").resolve("requirements.json");
        assertThat(catalog).doesNotExist();

        Files.createDirectories(checkout);
        sessions.capture(board("Use " + URL), draft);
        String written = Files.readString(catalog);
        assertThat(written).contains("Name is required").contains("ask_requirement");
        sessions.capture(board("Use " + URL), new CatalogDraft(List.of(new CatalogDraft.Criterion("REQ-9",
                "As a user, I want another, so that it is counted."))));
        assertThat(Files.readString(catalog)).isEqualTo(written);

        Files.writeString(catalog, "[]");
        assertThatThrownBy(() -> sessions.capture(board("Use " + URL), draft))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Could not write");

        Files.writeString(catalog, written);
        assertThat(sessions.prepare(board("Use " + URL))).isEmpty();
        sessions.capture(board("Use " + URL), draft);
        assertThat(Files.readString(catalog)).isEqualTo(written);
        assertThat(sessions.criteria(board("Use " + URL))).anyMatch(line -> line.contains("Name is required"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void theSpringListBeanIsTheGitClient() throws Exception {
        McpSyncClient git = gitThatClones();
        ObjectProvider<List<McpSyncClient>> provider = mock(ObjectProvider.class);
        when(provider.orderedStream()).thenAnswer(invocation -> java.util.stream.Stream.of(List.of(git), null));
        InMemoryPropositionRepository propositions = new InMemoryPropositionRepository();
        CheckoutSessions sessions = new CheckoutSessions(provider, Files.createTempDirectory("factory-sandbox").toString(),
                propositions, new AdmissionGates(propositions, LongTermSettings.defaults()),
                new InMemoryContextLocks(), Clock.systemUTC(), new InMemoryMemoryStore(Clock.systemUTC()));

        assertThat(sessions.prepare(board("Use " + URL))).isEmpty();
        assertThat(sessions.forAgent(AgentId.REQUIREMENTS_CATALOG, WORK)).extracting(tool -> tool.getToolDefinition().name())
                .contains("requirement_ask", "requirement_create", "validate_spec", "refine_requirement");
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
        SpecMemory recorded = new SpecMemory(propositions, new AdmissionGates(propositions, LongTermSettings.defaults()),
                new InMemoryContextLocks(), Clock.systemUTC());
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), sandbox.toString(), recorded);

        assertThat(sessions.prepare(board("Use " + URL))).isEmpty();
        assertThat(sessions.criteria(board("Use " + URL))).containsExactly("AC-1: the name is replaced");
        sessions.remember(board("Use " + URL));

        Files.writeString(catalog, "{\"requirements\":[]}");
        CheckoutSessions again = new CheckoutSessions(List.of(gitThatClones()), sandbox.toString(), recorded);
        assertThat(again.prepare(board("Use " + URL)).orElseThrow()).contains("no longer matches")
                .contains("branch: factory/" + WORK.value());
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
        SpecMemory recorded = new SpecMemory(propositions, new AdmissionGates(propositions, LongTermSettings.defaults()),
                new InMemoryContextLocks(), Clock.systemUTC());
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
                new AdmissionGates(propositions, LongTermSettings.defaults()), new InMemoryContextLocks(), Clock.systemUTC());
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
    void eachCheckoutGetsItsOwnCatalogTools() {
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), "target/agent-sandbox");
        BoardView board = board("Use " + URL + " and https://example.com/acme/widget");

        assertThat(sessions.prepare(board)).isEmpty();
        assertThat(sessions.prepare(board)).isEmpty();
        assertThat(sessions.forAgent(AgentId.READINESS, WORK)).isEmpty();
        List<ToolCallback> tools = sessions.forAgent(AgentId.REQUIREMENTS_CATALOG, WORK);
        assertThat(tools).extracting(tool -> tool.getToolDefinition().name())
                .contains("petstore-factory_requirement_ask", "widget_requirement_ask",
                        "petstore-factory_validate_spec", "widget_list_requirements");
    }

    @Test
    void oneCheckoutKeepsTheCatalogNameAndWritesTheAsk() {
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), "target/agent-sandbox");

        assertThat(sessions.prepare(board("Use " + URL))).isEmpty();
        ToolCallback ask = sessions.forAgent(AgentId.REQUIREMENTS_CATALOG, WORK).stream()
                .filter(tool -> tool.getToolDefinition().name().equals("requirement_ask")).findFirst().orElseThrow();
        assertThat(ask.call("{\"request\":\"Refunds are audited.\"}")).contains("ASK-001 recorded.");
    }

    @Test
    void aSessionIdChecksTheRepositoryOutUnderTheSandboxAndAParentSegmentIsRefused() throws Exception {
        Path sandbox = Files.createTempDirectory("factory-sandbox");
        CheckoutSessions sessions = new CheckoutSessions(List.of(gitThatClones()), sandbox.toString());

        assertThat(sessions.prepare(board("Use " + URL))).isEmpty();
        assertThat(sessions.forAgent(AgentId.REQUIREMENTS_CATALOG, WORK)).isNotEmpty();

        McpSyncClient git = gitThatClones();
        when(git.callTool(any(CallToolRequest.class))).thenThrow(new IllegalStateException("cloned"));
        CheckoutSessions refused = new CheckoutSessions(List.of(git), sandbox.toString());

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

    private static McpSyncClient gitThatClones() {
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
