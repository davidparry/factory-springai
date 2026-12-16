package com.davidparry.factory.adapter.agent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.davidparry.factory.adapter.readiness.ArchitectureMemory;
import com.davidparry.factory.adapter.readiness.ArchitectureSurveys;
import com.davidparry.factory.adapter.readiness.ClientCalls;
import com.davidparry.factory.adapter.readiness.GitCalls;
import com.davidparry.factory.adapter.readiness.McpCalls;
import com.davidparry.factory.adapter.readiness.SpecCalls;
import com.davidparry.factory.adapter.readiness.SpecMemory;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentObserver;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.longterm.AdmissionGates;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextLocks;
import com.davidparry.factory.domain.memory.MemoryId;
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

import org.springframework.ai.tool.ToolCallback;

/**
 * Checks the work's projects out under {@code factory.sandbox.root/<session>/<name>} through the
 * git MCP server. The architecture survey opens them first. {@code requirements.catalog} opens
 * them again, reusing a checkout that is already there, and then compares the spec catalog. The
 * projects are the URLs {@code repositories_for_client} returns for the work's client id. A board
 * URL is used only when that call returns none.
 *
 * <p>Each checkout's catalog, {@code requirements/requirements.json} and the files it includes, is
 * written only by its spec server, one {@code spec mcp serve} rooted at that checkout. The catalog
 * step does not run when a checkout's server is not configured, does not start, or finds the
 * catalog invalid. Before each catalog attempt the factory records the person's request there as
 * an ask; the catalog and design agents are given the server's requirement and spec tools, with
 * {@code by} pinned to automatic, and may write under it. What a reply holds that its agent did not
 * write, the factory writes through the same server ({@link SpecCalls}), and the server validates
 * the catalog after each step; a refusal or an invalid catalog takes back what the attempt wrote and
 * fails it. A person confirms each ask before design, and only that confirmation is sent
 * {@code by: user}. The first time the catalog opens a checkout in a session, the requirements
 * already in it are noted: they are what an overlap may name, and the criteria posted afterwards
 * are only those of the requirements the step added or reworded. Each call on an MCP server goes
 * through {@link McpCalls}, under the step it serves.
 */
@Component
public final class CheckoutSessions implements SessionRepositories, SpecTools {

    /** The file, relative to a checkout, its technical requirements go in. */
    private static final String TECHNICAL = "requirements/" + SpecDocument.TECHNICAL;

    /** Why a proposal a failed attempt left pending is set aside. */
    private static final String UNDONE = "the attempt that wrote it failed";

    private final List<McpSyncClient> clients;

    private final String sandbox;

    private final SpecMemory memory;

    private final ArchitectureSurveys surveys;

    /** The store the session directory is kept in. Null in a checkout that does not look up clients. */
    private final MemoryStore directory;

    /** How many requirements a catalog file holds before it takes no new ask. */
    private final int maxPerFile;

    private final Map<String, List<ToolCallback>> tools = new ConcurrentHashMap<>();

    private final Map<String, List<Path>> checkouts = new ConcurrentHashMap<>();

    /** Per session and checkout, the requirements its catalog held when the catalog step first opened it. */
    private final Map<String, Map<Path, List<SpecDocument.Entry>>> snapshots = new ConcurrentHashMap<>();

    /** Per checkout, the ask the catalog attempt running there writes under, and what the catalog held before it. */
    private final Map<Path, Attempt> catalogs = new ConcurrentHashMap<>();

    /** Per checkout, what its catalog held as the technical design attempt running there began. */
    private final Map<Path, Snapshot> designs = new ConcurrentHashMap<>();

    private McpSyncClient git;

    private boolean gitLookedUp;

    private McpSyncClient clientServer;

    private boolean clientLookedUp;

    /** Hears each call this class makes on an MCP server, under the step it serves. */
    private final AgentObserver observer;

    /** The spec server of each checkout, which the agents' requirement and spec tools call. */
    private final SpecSessions spec;

    @Autowired
    public CheckoutSessions(ObjectProvider<List<McpSyncClient>> clients,
            @Value("${factory.sandbox.root:target/agent-sandbox}") String sandbox,
            @Value("${factory.catalog.max-per-file:20}") int maxPerFile, PropositionRepository propositions,
            AdmissionGates gates, ContextLocks locks, Clock clock, MemoryStore directory,
            ObjectProvider<AgentObserver> observers, SpecSessions spec) {
        this(flatten(clients), sandbox, new SpecMemory(propositions, gates, locks, clock), directory,
                new ArchitectureMemory(propositions, gates, locks, clock),
                AgentObserver.all(observers.orderedStream().toList()), maxPerFile, spec);
    }

    CheckoutSessions(List<McpSyncClient> clients, String sandbox) {
        this(clients, sandbox, SpecMemory.none());
    }

    CheckoutSessions(List<McpSyncClient> clients, String sandbox, SpecSessions spec) {
        this(clients, sandbox, SpecMemory.none(), null, ArchitectureMemory.none(), AgentObserver.none(),
                SpecDocument.MAX_PER_FILE, spec);
    }

    CheckoutSessions(List<McpSyncClient> clients, String sandbox, SpecMemory memory) {
        this(clients, sandbox, memory, null);
    }

    CheckoutSessions(List<McpSyncClient> clients, String sandbox, SpecMemory memory, MemoryStore directory) {
        this(clients, sandbox, memory, directory, ArchitectureMemory.none());
    }

    CheckoutSessions(List<McpSyncClient> clients, String sandbox, SpecMemory memory, MemoryStore directory,
            ArchitectureMemory architectures) {
        this(clients, sandbox, memory, directory, architectures, AgentObserver.none());
    }

    CheckoutSessions(List<McpSyncClient> clients, String sandbox, SpecMemory memory, MemoryStore directory,
            ArchitectureMemory architectures, AgentObserver observer) {
        this(clients, sandbox, memory, directory, architectures, observer, SpecDocument.MAX_PER_FILE,
                SpecSessions.none());
    }

    CheckoutSessions(List<McpSyncClient> clients, String sandbox, SpecMemory memory, MemoryStore directory,
            ArchitectureMemory architectures, AgentObserver observer, int maxPerFile, SpecSessions spec) {
        this.clients = List.copyOf(Objects.requireNonNull(clients, "clients"));
        if (sandbox == null || sandbox.isBlank()) {
            throw new IllegalArgumentException("A sandbox directory is required.");
        }
        if (maxPerFile < 1) {
            throw new IllegalArgumentException("factory.catalog.max-per-file has to be at least 1.");
        }
        this.sandbox = sandbox.strip();
        this.memory = Objects.requireNonNull(memory, "memory");
        this.surveys = new ArchitectureSurveys(architectures);
        this.directory = directory;
        this.observer = Objects.requireNonNull(observer, "observer");
        this.maxPerFile = maxPerFile;
        this.spec = Objects.requireNonNull(spec, "spec");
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
        return this.surveys.surveyed(clientId(board), repositories(board, AgentId.ARCHITECTURE_SURVEY),
                Path.of(this.sandbox), board.work().value());
    }

    @Override
    public Optional<String> surveyInput(BoardView board) {
        return this.surveys.input(repositories(board, AgentId.ARCHITECTURE_SURVEY), Path.of(this.sandbox),
                board.work().value());
    }

    @Override
    public ArchitectureBrief acceptSurvey(BoardView board, String narrative) {
        return this.surveys.accept(board, clientId(board), repositories(board, AgentId.ARCHITECTURE_SURVEY),
                Path.of(this.sandbox), board.work().value(), narrative);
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
        AgentId step = catalog ? AgentId.REQUIREMENTS_CATALOG : AgentId.ARCHITECTURE_SURVEY;
        List<Found> repositories = repositories(board, step);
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
                GitCalls.clone(gitServer, repository.url(), session, step, this.observer);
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
                scaffold(checkout);
            }
            opened.add(checkout);
        }
        this.checkouts.put(session, List.copyOf(opened));
        if (!catalog) {
            return Optional.empty();
        }
        for (Path checkout : opened) {
            Optional<String> blocked = this.spec.require(checkout);
            if (blocked.isPresent()) {
                return blocked;
            }
        }
        Map<Path, List<SpecDocument.Entry>> before = this.snapshots.computeIfAbsent(session,
                key -> new ConcurrentHashMap<>());
        for (Path checkout : opened) {
            before.computeIfAbsent(checkout, CheckoutSessions::entries);
        }
        for (Path checkout : opened) {
            Optional<String> blocked = record(board, checkout);
            if (blocked.isPresent()) {
                return blocked;
            }
        }
        List<ToolCallback> callbacks = new ArrayList<>();
        for (Path checkout : opened) {
            callbacks.addAll(specTools(checkout, opened.size() > 1));
        }
        this.tools.put(session, List.copyOf(callbacks));
        return Optional.empty();
    }

    /**
     * Records the person's request in {@code checkout}'s catalog as the ask this catalog attempt
     * writes under, once its spec server finds the catalog valid. A catalog that holds no requirement
     * yet is not checked, because the spec tool refuses an empty one and a new project starts there.
     * The asks this run recorded on an earlier pass are taken back first, with everything under them,
     * so a step a person sent back starts again from the request. An ask with these words that nothing
     * was written under is taken up again rather than recorded twice. A catalog that does not
     * validate, or a call the server refuses, is the clarification to ask. Nothing is recorded without
     * a server or a request.
     */
    private Optional<String> record(BoardView board, Path checkout) {
        this.catalogs.remove(checkout);
        Optional<McpSyncClient> server = this.spec.client(checkout);
        String request = SpecDocument.request(board);
        if (server.isEmpty() || request.isEmpty()) {
            return Optional.empty();
        }
        String repository = checkout.getFileName().toString();
        AgentId step = AgentId.REQUIREMENTS_CATALOG;
        try {
            SpecDocument document = document(checkout);
            List<String> issues = document.entries().isEmpty() ? List.of()
                    : SpecCalls.validate(server.get(), step, this.observer);
            if (!issues.isEmpty()) {
                return Optional.of("The requirements catalog in " + repository + " does not pass the spec tool's"
                        + " validation: " + String.join("; ", issues) + ". Correct it in the repository, then answer.");
            }
            for (Line earlier : lines(board)) {
                if (earlier.repository().equals(repository) && asks(document).contains(earlier.ask())) {
                    SpecCalls.delete(server.get(), earlier.ask(), true, step, this.observer);
                }
            }
            document = document(checkout);
            Optional<String> empty = document.emptyAsk(request);
            String ask = empty.isPresent() ? empty.get() : ask(server.get(), document, request);
            this.catalogs.put(checkout, new Attempt(ask, Snapshot.of(document).without(ask)));
            return Optional.empty();
        }
        catch (IllegalStateException ex) {
            return Optional.of("The spec server refused the catalog step in " + repository + ": " + ex.getMessage());
        }
    }

    /**
     * Records {@code request} as a new ask: in the root while it holds fewer requirements than a file
     * may, otherwise in a file of the request's own, which the spec server includes first.
     */
    private String ask(McpSyncClient server, SpecDocument document, String request) {
        SpecDocument.Placement place = document.place(request);
        String file = "requirements/" + place.file();
        if (!place.included()) {
            SpecCalls.include(server, file, AgentId.REQUIREMENTS_CATALOG, this.observer);
        }
        return SpecCalls.ask(server, request, file, AgentId.REQUIREMENTS_CATALOG, this.observer);
    }

    @Override
    public List<String> write(BoardView board, CatalogDraft draft) {
        List<String> written = new ArrayList<>();
        for (Path checkout : destinations(board, AgentId.REQUIREMENTS_CATALOG)) {
            Attempt attempt = this.catalogs.get(checkout);
            if (attempt != null && writeCatalog(checkout, attempt, draft)) {
                written.add(checkout.getFileName() + " " + attempt.ask());
            }
        }
        return List.copyOf(written);
    }

    /**
     * Writes each requirement of {@code draft} under the attempt's ask, unless the agent wrote one
     * under it already, then validates the catalog. Whether the ask holds requirements afterwards:
     * one that holds none is taken back, and so is everything a refused attempt wrote. The checkout's
     * server is asked for again, because one that went idle during the step has been closed since.
     */
    private boolean writeCatalog(Path checkout, Attempt attempt, CatalogDraft draft) {
        AgentId step = AgentId.REQUIREMENTS_CATALOG;
        Optional<McpSyncClient> started = this.spec.client(checkout);
        if (started.isEmpty()) {
            this.catalogs.remove(checkout);
            throw refused(checkout, this.spec.require(checkout).orElse("its spec server did not start"));
        }
        McpSyncClient server = started.get();
        String refusal;
        try {
            SpecDocument document = document(checkout);
            if (attempt.before().ids().containsAll(document.derived(attempt.ask()))) {
                String file = fileOf(document, attempt.ask());
                for (SpecDocument.Drafted requirement : SpecDocument.drafted(draft.criteria())) {
                    SpecCalls.create(server, attempt.ask(), requirement.title(), requirement.story(),
                            requirement.criteria(), file, step, this.observer);
                }
            }
            refusal = invalid(server, step);
        }
        catch (SpecCalls.Refused ex) {
            refusal = ex.getMessage();
        }
        boolean holds = refusal == null && !document(checkout).derived(attempt.ask()).isEmpty();
        if (!holds) {
            undo(server, checkout, attempt.before(), step);
            this.catalogs.remove(checkout);
        }
        if (refusal != null) {
            throw refused(checkout, refusal);
        }
        return holds;
    }

    @Override
    public void beginDesign(BoardView board) {
        for (Path checkout : destinations(board, AgentId.DESIGN_TECHNICAL)) {
            if (this.spec.client(checkout).isPresent()) {
                this.designs.put(checkout, Snapshot.of(document(checkout)));
            }
        }
    }

    @Override
    public void acceptDesign(BoardView board, String narrative, List<TechnicalRequirement> requirements) {
        Objects.requireNonNull(board, "board");
        for (Path checkout : destinations(board, AgentId.DESIGN_TECHNICAL)) {
            Optional<McpSyncClient> server = this.spec.client(checkout);
            List<String> ids = server.isPresent() ? technical(server.get(), board, checkout, requirements) : List.of();
            writeDesign(checkout, narrative,
                    document(checkout).entries().stream().filter(entry -> ids.contains(entry.id())).toList());
        }
    }

    /**
     * Writes {@code requirements} into {@code requirements/technical.json}, which the spec tool
     * includes first, under the ask the catalog step recorded, the newest ask when that one is gone,
     * or under none when the catalog holds no ask, unless the design agent wrote a requirement in
     * that file during the attempt; then validates the catalog. The ids of the attempt's technical
     * requirements.
     */
    private List<String> technical(McpSyncClient server, BoardView board, Path checkout,
            List<TechnicalRequirement> requirements) {
        AgentId step = AgentId.DESIGN_TECHNICAL;
        Snapshot begun = this.designs.remove(checkout);
        Snapshot before = begun != null ? begun : Snapshot.of(document(checkout));
        List<String> ids = new ArrayList<>();
        String refusal;
        try {
            SpecDocument document = document(checkout);
            document.entries().stream().filter(entry -> !before.ids().contains(entry.id())
                    && TECHNICAL.equals(entry.file())).forEach(entry -> ids.add(entry.id()));
            if (ids.isEmpty()) {
                if (!requirements.isEmpty() && !document.includes(SpecDocument.TECHNICAL)) {
                    SpecCalls.include(server, TECHNICAL, step, this.observer);
                }
                String parent = parent(board, checkout, document);
                for (TechnicalRequirement requirement : requirements) {
                    ids.add(SpecCalls.create(server, parent, requirement.title(), requirement.story(),
                            List.of(requirement.criterion()), TECHNICAL, step, this.observer));
                }
            }
            refusal = invalid(server, step);
        }
        catch (IllegalStateException ex) {
            refusal = ex.getMessage();
        }
        if (refusal != null) {
            undo(server, checkout, before, step);
            throw refused(checkout, refusal);
        }
        return ids;
    }

    /** The ask the catalog step recorded in {@code checkout}, the newest ask when that one is gone, or none. */
    private static String parent(BoardView board, Path checkout, SpecDocument document) {
        Set<String> asks = asks(document);
        String repository = checkout.getFileName().toString();
        return lines(board).stream().filter(line -> line.repository().equals(repository) && asks.contains(line.ask()))
                .map(Line::ask).findFirst().or(document::latestAsk).orElse("");
    }

    private static void writeDesign(Path checkout, String narrative, List<SpecDocument.Entry> requirements) {
        Path file = checkout.resolve("design").resolve("technical-design.md");
        StringBuilder text = new StringBuilder("# Technical design\n\n");
        if (narrative != null && !narrative.isBlank()) {
            text.append(narrative.strip()).append("\n");
        }
        for (SpecDocument.Entry requirement : requirements) {
            text.append("\n## ").append(requirement.id()).append("\n\n").append(requirement.title()).append("\n\n");
            requirement.criteria().forEach(criterion -> text.append(criterion).append('\n'));
        }
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, text.toString());
        }
        catch (IOException ex) {
            throw new IllegalStateException("Could not write the technical design for " + checkout, ex);
        }
    }

    @Override
    public Optional<String> unconfirmed(BoardView board) {
        List<String> outlines = new ArrayList<>();
        for (Recorded recorded : unconfirmedAsks(board)) {
            outlines.add(recorded.repository() + ":\n" + document(recorded.checkout()).outline(recorded.ask()));
        }
        return outlines.isEmpty() ? Optional.empty() : Optional.of(String.join("\n\n", outlines));
    }

    @Override
    public Optional<String> confirm(BoardView board) {
        List<String> reasons = new ArrayList<>();
        for (Recorded recorded : unconfirmedAsks(board)) {
            String named = recorded.repository() + " " + recorded.ask();
            Optional<McpSyncClient> server = this.spec.client(recorded.checkout());
            if (server.isEmpty()) {
                reasons.add(named + ": its spec server did not start");
                continue;
            }
            try {
                SpecCalls.Standing standing = SpecCalls.confirm(server.get(), recorded.ask(),
                        document(recorded.checkout()).approvable(recorded.ask()), AgentId.REQUIREMENTS_CATALOG,
                        this.observer);
                if (!standing.ready()) {
                    reasons.add(named + " is not ready: " + String.join("; ", standing.reasons()));
                }
            }
            catch (SpecCalls.Refused ex) {
                reasons.add(named + ": " + ex.getMessage());
            }
        }
        return reasons.isEmpty() ? Optional.empty() : Optional.of(String.join("\n", reasons));
    }

    /**
     * Each ask the catalog step recorded on {@code board} that its checkout's catalog holds, and does
     * not hold both confirmed and ready.
     */
    private List<Recorded> unconfirmedAsks(BoardView board) {
        List<Recorded> found = new ArrayList<>();
        for (Line line : lines(board)) {
            Path checkout = Path.of(this.sandbox).resolve(board.work().value()).resolve(line.repository());
            SpecDocument document = document(checkout);
            if (asks(document).contains(line.ask())
                    && !(document.confirmed(line.ask()) && document.ready(line.ask()))) {
                found.add(new Recorded(line.repository(), checkout, line.ask()));
            }
        }
        return found;
    }

    /** The asks the catalog step recorded on {@code board}, each line a repository and an ask id. */
    private static List<Line> lines(BoardView board) {
        List<Line> lines = new ArrayList<>();
        for (String line : board.latest(MemoryId.ASKS, String.class).orElse("").split("\n")) {
            int cut = line.lastIndexOf(' ');
            if (cut > 0) {
                lines.add(new Line(line.substring(0, cut), line.substring(cut + 1)));
            }
        }
        return lines;
    }

    /**
     * Takes back what an attempt wrote in {@code checkout}: each requirement its catalog did not hold
     * before, an ask with everything derived from it, then sets aside each proposal the deletions
     * left pending on an ask that was there before.
     */
    private void undo(McpSyncClient server, Path checkout, Snapshot before, AgentId step) {
        SpecDocument document = document(checkout);
        Set<String> gone = new HashSet<>(before.ids());
        for (SpecDocument.Entry entry : document.entries()) {
            if (gone.add(entry.id())) {
                SpecCalls.delete(server, entry.id(), entry.ask(), step, this.observer);
                gone.addAll(document.derived(entry.id()));
            }
        }
        for (Map.Entry<String, List<Integer>> open : document(checkout).pending().entrySet()) {
            List<Integer> earlier = before.pending().getOrDefault(open.getKey(), List.of());
            List<Integer> stale = open.getValue().stream().filter(number -> !earlier.contains(number)).toList();
            if (!stale.isEmpty()) {
                SpecCalls.exclude(server, open.getKey(), stale, UNDONE, step, this.observer);
            }
        }
    }

    /** What {@code validate_spec} finds wrong with the catalog, or {@code null} when it is valid. */
    private String invalid(McpSyncClient server, AgentId step) {
        List<String> issues = SpecCalls.validate(server, step, this.observer);
        return issues.isEmpty() ? null : "validate_spec found " + String.join("; ", issues);
    }

    /** The attempt's failure. What the server quoted from the reply is left out, as a failure's detail must. */
    private static StepFailureException refused(Path checkout, String refusal) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.SPEC_REFUSED,
                "the spec server refused what the attempt wrote in " + checkout.getFileName() + ": "
                        + refusal.replaceAll("\"[^\"]*\"", "\"...\"")));
    }

    private SpecDocument document(Path checkout) {
        try {
            return SpecDocument.load(catalog(checkout), this.maxPerFile);
        }
        catch (IOException ex) {
            throw new UncheckedIOException("Could not read the requirements catalog in " + checkout, ex);
        }
    }

    private static Set<String> asks(SpecDocument document) {
        return document.entries().stream().filter(SpecDocument.Entry::ask).map(SpecDocument.Entry::id)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static String fileOf(SpecDocument document, String id) {
        return document.entries().stream().filter(entry -> entry.id().equals(id)).map(SpecDocument.Entry::file)
                .findFirst().orElse("");
    }

    @Override
    public List<String> criteria(BoardView board) {
        String session = board.work().value();
        Map<Path, List<SpecDocument.Entry>> before = this.snapshots.getOrDefault(session, Map.of());
        List<String> lines = new ArrayList<>();
        for (Path checkout : this.checkouts.getOrDefault(session, List.of())) {
            lines.addAll(SpecCheckpoint.lines(catalog(checkout), before.getOrDefault(checkout, List.of())));
        }
        return List.copyOf(lines);
    }

    /**
     * The requirements the catalogs held when the catalog step first opened them in this session.
     * With more than one checkout, each file is shown under its repository's name.
     */
    @Override
    public List<SpecDocument.Entry> existing(BoardView board) {
        String session = board.work().value();
        Map<Path, List<SpecDocument.Entry>> before = this.snapshots.getOrDefault(session, Map.of());
        List<Path> opened = this.checkouts.getOrDefault(session, List.of());
        List<SpecDocument.Entry> entries = new ArrayList<>();
        for (Path checkout : opened) {
            String repository = checkout.getFileName().toString();
            for (SpecDocument.Entry entry : before.getOrDefault(checkout, List.of())) {
                entries.add(opened.size() == 1 ? entry : new SpecDocument.Entry(entry.id(), entry.title(),
                        repository + "/" + entry.file(), entry.ask(), entry.wording(), entry.criteria()));
            }
        }
        return List.copyOf(entries);
    }

    @Override
    public String release() {
        return this.spec.release();
    }

    @Override
    public void remember(BoardView board) {
        for (Found repository : repositories(board, AgentId.REQUIREMENTS_CATALOG)) {
            Path checkout = Path.of(this.sandbox).resolve(board.work().value()).resolve(repository.name());
            this.memory.pin(board, checkout, repository.url(), repository.name());
        }
    }

    /** The agents that work from the requirements are given the spec tools, not the survey or the judge. */
    @Override
    public List<ToolCallback> forAgent(AgentId agent, WorkId work) {
        return SpecMcpTools.specAgent(agent) ? this.tools.getOrDefault(work.value(), List.of()) : List.of();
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

    /**
     * An empty catalog in a checkout that holds none, so its spec server has a project to read:
     * the server refuses a root with no {@code requirements/requirements.json}. It is written only
     * after the drift check, which takes a missing catalog for a fresh checkout, not a changed one.
     */
    private static void scaffold(Path checkout) {
        Path catalog = catalog(checkout);
        if (Files.isRegularFile(catalog)) {
            return;
        }
        try {
            Files.createDirectories(catalog.getParent());
            Files.writeString(catalog, "{\"project\":\"" + checkout.getFileName() + "\",\"requirements\":[]}");
        }
        catch (IOException ex) {
            throw new IllegalStateException("Could not write the empty catalog in " + checkout, ex);
        }
    }

    private static Path catalog(Path checkout) {
        return checkout.resolve("requirements").resolve("requirements.json");
    }

    /** The spec tools of one checkout, named for its repository when the session holds more than one. */
    private List<ToolCallback> specTools(Path checkout, boolean prefix) {
        String repository = checkout.getFileName().toString();
        List<ToolCallback> callbacks = new ArrayList<>();
        for (ToolCallback callback : this.spec.tools(checkout)) {
            callbacks.add(prefix ? new PrefixedToolCallback(repository, callback) : callback);
        }
        return callbacks;
    }

    /** The requirements {@code checkout}'s catalog holds now, or null when it cannot be read. */
    private static List<SpecDocument.Entry> entries(Path checkout) {
        try {
            return SpecDocument.load(catalog(checkout)).entries();
        }
        catch (IOException ex) {
            return null;
        }
    }

    /**
     * The project URLs {@code repositories_for_client} returned for this work's client id. Empty
     * when the work has no client id, the client server is not configured, it failed, or the reply
     * names no https project. Readiness asks: its message and its guard read the projects.
     */
    public List<Found> projects(BoardView board) {
        return projects(board, AgentId.READINESS);
    }

    private List<Found> projects(BoardView board, AgentId step) {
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
            return RepositoryUrls.find(ClientCalls.repositories(server, clientId.get(), step, this.observer));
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

    private List<Path> destinations(BoardView board, AgentId step) {
        List<Path> opened = this.checkouts.getOrDefault(board.work().value(), List.of());
        if (!opened.isEmpty()) {
            return opened;
        }
        List<Path> found = new ArrayList<>();
        for (Found repository : repositories(board, step)) {
            Path checkout = Path.of(this.sandbox).resolve(board.work().value()).resolve(repository.name());
            if (Files.isDirectory(checkout)) {
                found.add(checkout);
            }
        }
        return found;
    }

    private List<Found> repositories(BoardView board, AgentId step) {
        List<Found> mapped = projects(board, step);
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

    /** A catalog attempt: the ask it writes under, and what the catalog held before. */
    private record Attempt(String ask, Snapshot before) {
    }

    /** What a catalog held: its requirement ids, and each ask's proposals still pending. */
    private record Snapshot(Set<String> ids, Map<String, List<Integer>> pending) {

        static Snapshot of(SpecDocument document) {
            return new Snapshot(document.entries().stream().map(SpecDocument.Entry::id)
                    .collect(Collectors.toUnmodifiableSet()), document.pending());
        }

        /** The same, without {@code id}, so taking the attempt back takes {@code id} back too. */
        Snapshot without(String id) {
            Set<String> kept = new HashSet<>(this.ids);
            kept.remove(id);
            return new Snapshot(Set.copyOf(kept), this.pending);
        }
    }

    /** One line of the asks the catalog step recorded on a board: a repository and an ask id. */
    private record Line(String repository, String ask) {
    }

    /** An ask the catalog step recorded, with the checkout whose catalog holds it. */
    private record Recorded(String repository, Path checkout, String ask) {
    }
}
