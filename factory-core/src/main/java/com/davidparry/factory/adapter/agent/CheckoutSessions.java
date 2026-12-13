package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.davidparry.factory.adapter.readiness.ArchitectureMemory;
import com.davidparry.factory.adapter.readiness.ArchitectureSurveys;
import com.davidparry.factory.adapter.readiness.ClientCalls;
import com.davidparry.factory.adapter.readiness.GitCalls;
import com.davidparry.factory.adapter.readiness.SpecMemory;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.longterm.AdmissionGates;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ArchitectureBrief;
import com.davidparry.factory.domain.readiness.CatalogDraft;
import com.davidparry.factory.domain.readiness.SpecDocument;
import com.davidparry.factory.domain.readiness.RepositoryUrls;
import com.davidparry.factory.domain.run.SessionIndex;
import com.davidparry.factory.domain.readiness.RepositoryUrls.Found;
import com.davidparry.factory.domain.readiness.SessionRepositories;
import com.davidparry.factory.domain.readiness.SpecCheckpoint;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.Tool;

import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;

/**
 * Checks the work's projects out under {@code factory.sandbox.root/<session>/<name>} through the
 * git MCP server. The architecture survey opens them first. {@code requirements.catalog} opens
 * them again, reusing a checkout that is already there, and then compares the spec catalog. The
 * projects are the URLs {@code repositories_for_client} returns for the work's client id. A board
 * URL is used only when that call returns none. The catalog agent is given this factory's catalog
 * tools for each checkout, which write and check {@code requirements/requirements.json}. Other
 * agents are not.
 */
@Component
public final class CheckoutSessions implements SessionRepositories, SpecTools {

    private final List<McpSyncClient> clients;

    private final String sandbox;

    private final SpecMemory memory;

    private final ArchitectureSurveys surveys;

    /** The store the session directory is kept in. Null in a checkout that does not look up clients. */
    private final MemoryStore directory;

    private final Map<String, List<ToolCallback>> tools = new ConcurrentHashMap<>();

    private final Map<String, List<Path>> checkouts = new ConcurrentHashMap<>();

    private McpSyncClient git;

    private boolean gitLookedUp;

    private McpSyncClient clientServer;

    private boolean clientLookedUp;

    @Autowired
    public CheckoutSessions(ObjectProvider<List<McpSyncClient>> clients,
            @Value("${factory.sandbox.root:target/agent-sandbox}") String sandbox, PropositionRepository propositions,
            AdmissionGates gates, ContextLocks locks, Clock clock, MemoryStore directory) {
        this(flatten(clients), sandbox, new SpecMemory(propositions, gates, locks, clock), directory,
                new ArchitectureMemory(propositions, gates, locks, clock));
    }

    CheckoutSessions(List<McpSyncClient> clients, String sandbox) {
        this(clients, sandbox, SpecMemory.none());
    }

    CheckoutSessions(List<McpSyncClient> clients, String sandbox, SpecMemory memory) {
        this(clients, sandbox, memory, null);
    }

    CheckoutSessions(List<McpSyncClient> clients, String sandbox, SpecMemory memory, MemoryStore directory) {
        this(clients, sandbox, memory, directory, ArchitectureMemory.none());
    }

    CheckoutSessions(List<McpSyncClient> clients, String sandbox, SpecMemory memory, MemoryStore directory,
            ArchitectureMemory architectures) {
        this.clients = List.copyOf(Objects.requireNonNull(clients, "clients"));
        if (sandbox == null || sandbox.isBlank()) {
            throw new IllegalArgumentException("A sandbox directory is required.");
        }
        this.sandbox = sandbox.strip();
        this.memory = Objects.requireNonNull(memory, "memory");
        this.surveys = new ArchitectureSurveys(architectures);
        this.directory = directory;
    }

    @Override
    public Optional<String> open(BoardView board) {
        return checkout(board, false);
    }

    @Override
    public Optional<String> prepare(BoardView board) {
        return checkout(board, true);
    }

    @Override
    public Optional<ArchitectureBrief> surveyed(BoardView board) {
        return this.surveys.surveyed(clientId(board), repositories(board), Path.of(this.sandbox), board.work().value());
    }

    @Override
    public Optional<String> surveyInput(BoardView board) {
        return this.surveys.input(repositories(board), Path.of(this.sandbox), board.work().value());
    }

    @Override
    public ArchitectureBrief acceptSurvey(BoardView board, String narrative) {
        return this.surveys.accept(board, clientId(board), repositories(board), Path.of(this.sandbox),
                board.work().value(), narrative);
    }

    /**
     * The stored brief of one area of {@code url}, or a fresh excerpt of that area when its files
     * changed. The path is the checkout {@link #open} made for this work.
     */
    public String architectureArea(BoardView board, String url, String areaId) {
        List<Found> found = RepositoryUrls.find(url == null ? "" : url);
        if (found.isEmpty()) {
            return "That is not a repository this factory can check out.";
        }
        Path checkout = Path.of(this.sandbox).resolve(board.work().value()).resolve(found.getFirst().name());
        return this.surveys.area(board, checkout, found.getFirst().url(), areaId == null ? "" : areaId.strip());
    }

    private Optional<String> checkout(BoardView board, boolean catalog) {
        sandbox();
        List<Found> repositories = repositories(board);
        if (repositories.isEmpty()) {
            return Optional.empty();
        }
        String session = board.work().value();
        if (session.equals(".") || session.equals("..") || session.indexOf('/') >= 0 || session.indexOf('\\') >= 0) {
            return Optional.of("The session id has to be one path segment.");
        }
        McpSyncClient gitServer = git();
        if (gitServer == null) {
            return Optional.of("The git server is not configured.");
        }
        List<Path> opened = new ArrayList<>();
        for (Found repository : repositories) {
            try {
                GitCalls.clone(gitServer, repository.url(), session);
            }
            catch (RuntimeException ex) {
                String message = ex.getMessage();
                return Optional.of(message == null || message.isBlank() ? "The repository could not be checked out."
                        : message);
            }
            Path checkout = Path.of(this.sandbox).resolve(session).resolve(repository.name());
            if (catalog) {
                Optional<String> drift = this.memory.drift(repository.name(), catalog(checkout));
                if (drift.isPresent()) {
                    return drift;
                }
            }
            opened.add(checkout);
        }
        this.checkouts.put(session, List.copyOf(opened));
        if (catalog) {
            this.tools.put(session, catalogTools(opened));
        }
        return Optional.empty();
    }

    @Override
    public void acceptDesign(BoardView board, String narrative, List<SpecDocument.Addition> additions) {
        Objects.requireNonNull(board, "board");
        for (Path checkout : destinations(board)) {
            Path file = catalog(checkout);
            try {
                SpecDocument document = SpecDocument.load(file, checkout.getFileName().toString());
                List<String> ids = document.addTechnical(additions);
                if (document.changed()) {
                    document.store(file);
                }
                writeDesign(checkout, narrative, ids, additions);
            }
            catch (IOException ex) {
                throw new IllegalStateException("Could not write the technical design for " + checkout, ex);
            }
        }
    }

    private static void writeDesign(Path checkout, String narrative, List<String> ids,
            List<SpecDocument.Addition> additions) throws IOException {
        Path file = checkout.resolve("design").resolve("technical-design.md");
        Files.createDirectories(file.getParent());
        StringBuilder text = new StringBuilder("# Technical design\n\n");
        if (narrative != null && !narrative.isBlank()) {
            text.append(narrative.strip()).append("\n");
        }
        List<SpecDocument.Addition> written = additions == null ? List.of() : additions;
        for (int index = 0; index < ids.size() && index < written.size(); index++) {
            SpecDocument.Addition addition = written.get(index);
            text.append("\n## ").append(ids.get(index)).append("\n\n");
            text.append(addition.title()).append("\n\n");
            text.append("Given ").append(addition.given()).append('\n');
            text.append("When ").append(addition.when()).append('\n');
            text.append("Then ").append(addition.then()).append('\n');
        }
        Files.writeString(file, text.toString());
    }

    @Override
    public void capture(BoardView board, CatalogDraft draft) {
        if (draft == null || draft.criteria().isEmpty()) {
            return;
        }
        String request = board.latest(com.davidparry.factory.domain.memory.MemoryId.REQUIREMENTS, String.class)
                .orElse("");
        for (Path checkout : destinations(board)) {
            Path file = catalog(checkout);
            try {
                SpecDocument document = SpecDocument.load(file, checkout.getFileName().toString());
                document.capture(request, draft.criteria());
                if (document.changed()) {
                    document.store(file);
                }
            }
            catch (IOException ex) {
                throw new IllegalStateException("Could not write " + file, ex);
            }
        }
    }

    @Override
    public List<String> criteria(BoardView board) {
        List<String> lines = new ArrayList<>();
        for (Path checkout : this.checkouts.getOrDefault(board.work().value(), List.of())) {
            lines.addAll(SpecCheckpoint.lines(catalog(checkout)));
        }
        return List.copyOf(lines);
    }

    @Override
    public void remember(BoardView board) {
        for (Found repository : repositories(board)) {
            Path checkout = Path.of(this.sandbox).resolve(board.work().value()).resolve(repository.name());
            this.memory.pin(board, checkout, repository.url(), repository.name());
        }
    }

    @Override
    public List<ToolCallback> forAgent(AgentId agent, WorkId work) {
        if (!AgentId.REQUIREMENTS_CATALOG.equals(agent)) {
            return List.of();
        }
        return this.tools.getOrDefault(work.value(), List.of());
    }

    private void sandbox() {
        Path root = Path.of(this.sandbox);
        if (Files.isDirectory(root)) {
            if (!Files.isWritable(root)) {
                throw unavailable(root);
            }
            return;
        }
        if (Files.exists(root)) {
            throw unavailable(root);
        }
        try {
            Files.createDirectories(root);
        }
        catch (IOException ex) {
            throw unavailable(root);
        }
    }

    private static StepFailureException unavailable(Path root) {
        return new StepFailureException(new StepFailure.Fatal(ReasonCode.SANDBOX_UNAVAILABLE,
                "The sandbox " + root + " could not be created."));
    }

    private static Path catalog(Path checkout) {
        return checkout.resolve("requirements").resolve("requirements.json");
    }

    private static List<ToolCallback> catalogTools(List<Path> opened) {
        boolean prefix = opened.size() > 1;
        List<ToolCallback> callbacks = new ArrayList<>();
        for (Path checkout : opened) {
            String repository = checkout.getFileName().toString();
            for (ToolCallback callback : ToolCallbacks.from(new CatalogTools(checkout))) {
                callbacks.add(prefix ? new PrefixedToolCallback(repository, callback) : callback);
            }
        }
        return List.copyOf(callbacks);
    }

    /**
     * The project URLs {@code repositories_for_client} returned for this work's client id. Empty
     * when the work has no client id, the client server is not configured, or the reply names no
     * https project.
     */
    public List<Found> projects(BoardView board) {
        Objects.requireNonNull(board, "board");
        if (this.directory == null) {
            return List.of();
        }
        Optional<String> clientId = new SessionIndex(this.directory).find(board.work().value()).map(ref -> ref.clientId());
        if (clientId.isEmpty()) {
            return List.of();
        }
        McpSyncClient server = client();
        if (server == null) {
            return List.of();
        }
        try {
            return RepositoryUrls.find(ClientCalls.repositories(server, clientId.get()));
        }
        catch (RuntimeException ex) {
            return List.of();
        }
    }

    private String clientId(BoardView board) {
        if (this.directory == null) {
            return "";
        }
        return new SessionIndex(this.directory).find(board.work().value()).map(ref -> ref.clientId()).orElse("");
    }

    private List<Path> destinations(BoardView board) {
        List<Path> opened = this.checkouts.getOrDefault(board.work().value(), List.of());
        if (!opened.isEmpty()) {
            return opened;
        }
        List<Path> found = new ArrayList<>();
        for (Found repository : repositories(board)) {
            Path checkout = Path.of(this.sandbox).resolve(board.work().value()).resolve(repository.name());
            if (Files.isDirectory(checkout)) {
                found.add(checkout);
            }
        }
        return found;
    }

    private List<Found> repositories(BoardView board) {
        List<Found> mapped = projects(board);
        return mapped.isEmpty() ? RepositoryUrls.in(board) : mapped;
    }

    private McpSyncClient git() {
        if (this.gitLookedUp) {
            return this.git;
        }
        this.gitLookedUp = true;
        for (McpSyncClient client : this.clients) {
            try {
                boolean clones = client.listTools().tools().stream().map(Tool::name)
                        .anyMatch("clone_repository"::equals);
                if (clones) {
                    this.git = client;
                    return client;
                }
            }
            catch (RuntimeException ex) {
                // A client that is not the git server, or one that is not up, is skipped.
            }
        }
        return null;
    }

    private McpSyncClient client() {
        if (this.clientLookedUp) {
            return this.clientServer;
        }
        this.clientLookedUp = true;
        for (McpSyncClient candidate : this.clients) {
            try {
                boolean maps = candidate.listTools().tools().stream().map(Tool::name)
                        .anyMatch("repositories_for_client"::equals);
                if (maps) {
                    this.clientServer = candidate;
                    return candidate;
                }
            }
            catch (RuntimeException ex) {
                // A client that is not the client server, or one that is not up, is skipped.
            }
        }
        return null;
    }

    private static List<McpSyncClient> flatten(ObjectProvider<List<McpSyncClient>> clients) {
        List<McpSyncClient> found = new ArrayList<>();
        for (List<McpSyncClient> list : clients.orderedStream().toList()) {
            if (list != null) {
                found.addAll(list);
            }
        }
        return List.copyOf(found);
    }
}
