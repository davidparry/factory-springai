package com.davidparry.factory.admin;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Predicate;

import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.davidparry.factory.adapter.improvement.LocalChanges;
import com.davidparry.factory.backend.BackendSelection;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.PassView;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionQuery;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.longterm.PropositionStatus;
import com.davidparry.factory.domain.memory.ContextEntry;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.ContextRepository;
import com.davidparry.factory.domain.memory.MemoryContext;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryEntry;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryScope;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.ApplicationLocator;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunState;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * The admin API for the factory: passes, their replay, and the judgments and pull requests that
 * came out of them. Metrics are read from this process. Nothing here links to Grafana.
 */
@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })
public class AdminController {

    private final ImprovementStore store;

    private final Environment environment;

    private final MeterRegistry meters;

    private final MemoryStore boards;

    private final ContextRepository contexts;

    private final PropositionRepository propositions;

    private final MemoryCodec codec;

    private final LocalChanges local;

    private final MemoryScope scope;

    public AdminController(ImprovementStore store, Environment environment, MeterRegistry meters, MemoryStore boards,
            ContextRepository contexts, PropositionRepository propositions, MemoryCodec codec, LocalChanges local,
            MemoryScope scope) {
        this.store = store;
        this.environment = environment;
        this.meters = meters;
        this.boards = boards;
        this.contexts = contexts;
        this.propositions = propositions;
        this.codec = codec;
        this.local = local;
        this.scope = scope;
    }

    /** Backends, pass counts and the {@code app.ai} meters this process is publishing. */
    @GetMapping("/overview")
    public Overview overview() {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (PassView pass : this.store.list()) {
            counts.merge(pass.state(), 1L, Long::sum);
        }
        Map<String, String> backends = new LinkedHashMap<>();
        BackendSelection.from(this.environment).choices()
                .forEach(choice -> backends.put(choice.component().id(), String.join(",", choice.backends())));
        List<String> meters = this.meters.getMeters().stream()
                .map(Meter::getId)
                .map(id -> id.getName())
                .filter(name -> name.startsWith("app.ai."))
                .sorted()
                .distinct()
                .toList();
        return new Overview(backends, counts, meters);
    }

    /** Every recorded pass, oldest first. */
    @GetMapping("/runs")
    public List<RunSummary> runs() {
        return this.store.list().stream().map(this::summary).toList();
    }

    /** One pass, its ordered replay and its judgments. */
    @GetMapping("/runs/{id}")
    public RunDetail run(@PathVariable UUID id) {
        PassView pass = this.store.get(id).orElseThrow(() -> new NotFound(id));
        List<TurnView> turns = this.store.turns(id).stream().map(AdminController::turn).toList();
        List<JudgmentView> judgments = this.store.judgments(id).stream().map(this::judgment).toList();
        return new RunDetail(summary(pass), turns, judgments);
    }

    /**
     * Lifecycle of every finished pass: the dossier was stored, judgment started and was written,
     * and either a pull request was opened or the instructions were stored.
     */
    @GetMapping("/events")
    public List<EventView> events() {
        List<EventView> events = new ArrayList<>();
        for (PassView pass : this.store.list()) {
            if ("OPEN".equals(pass.state())) {
                continue;
            }
            long sequence = 1;
            events.add(event(pass, sequence++, "dossier stored"));
            if ("JUDGED".equals(pass.state())) {
                events.add(event(pass, sequence++, "judgment started"));
            }
            for (Judgment judgment : this.store.judgments(pass.id())) {
                events.add(event(pass, sequence++, "judgment written"));
                events.add(event(pass, sequence++, judgment.pullRequest() == null ? "instruction stored"
                        : "pull request opened"));
            }
        }
        return events;
    }

    /** Every suggestion, with the conversation stored as its evidence. */
    @GetMapping("/improvements")
    public List<ImprovementView> improvements() {
        return this.store.list().stream().flatMap(pass -> {
            List<TurnView> evidence = this.store.turns(pass.id()).stream().map(AdminController::turn).toList();
            List<String> contexts = memory(pass.work()).sessionContexts();
            return this.store.judgments(pass.id()).stream()
                    .map(judgment -> this.improvement(pass, judgment, contexts, evidence));
        }).toList();
    }

    /**
     * Removes one suggestion. When it is the last suggestion on the pass, the learning conversation
     * goes with it. The board, contexts and long-term propositions stay.
     */
    @DeleteMapping("/improvements/{id}/{agent}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteImprovement(@PathVariable UUID id, @PathVariable String agent) {
        if (!this.store.deleteSuggestion(id, agent)) {
            throw new NotFound("No suggestion by " + agent + " on pass " + id);
        }
    }

    /** The board and the passes that share one work id. */
    @GetMapping("/works/{work}")
    public WorkView work(@PathVariable String work) {
        WorkId id = new WorkId(work);
        List<RunLink> runs = links(pass -> pass.work().equals(id));
        MemoryAreas areas = memory(id);
        if (runs.isEmpty() && areas.board().isEmpty()) {
            throw new NotFound("No work " + work);
        }
        return new WorkView(work, areas, runs);
    }

    /**
     * One context, the version a typed edit names, its long-term propositions, and the passes whose
     * session includes it.
     */
    @GetMapping("/contexts/{id}")
    public ContextView context(@PathVariable String id) {
        ContextId contextId = new ContextId(id);
        List<RunLink> runs = links(pass -> memory(pass.work()).sessionContexts().contains(id));
        Optional<MemoryContext> stored = this.contexts.findById(contextId);
        List<ContextEntryView> entries = stored
                .map(context -> context.entries().stream().map(AdminController::contextEntry).toList())
                .orElse(List.of());
        List<LevelView> levels = levels(contextId);
        if (stored.isEmpty() && runs.isEmpty() && levels.isEmpty()) {
            throw new NotFound("No context " + id);
        }
        return new ContextView(id, stored.map(MemoryContext::version).orElse(null), entries, levels, runs);
    }

    private RunSummary summary(PassView pass) {
        return new RunSummary(pass.id(), pass.work().value(), pass.status() == null ? null : pass.status().code(),
                pass.state(), pass.opened().toString(), pass.metrics(), memory(pass.work()));
    }

    private static TurnView turn(ReplayTurn turn) {
        return new TurnView(turn.sequence(), turn.kind().name(), turn.agent(), turn.attempt(), turn.parentAgent(),
                turn.model(), turn.payload());
    }

    private JudgmentView judgment(Judgment judgment) {
        return new JudgmentView(judgment.agent(), judgment.verdict().code(), judgment.changeKind().code(),
                judgment.suggestion(), judgment.pullRequest(), judgment.publishNote(), judgment.branch(),
                shownDiff(judgment), judgment.edits().stream().map(AdminController::edit).toList());
    }

    private ImprovementView improvement(PassView pass, Judgment judgment, List<String> contexts,
            List<TurnView> evidence) {
        List<FileEditView> edits = judgment.edits().stream().map(AdminController::edit).toList();
        return new ImprovementView(pass.id(), pass.work().value(), pass.state(), contexts, judgment.agent(),
                judgment.verdict().code(), judgment.changeKind().code(), judgment.suggestion(),
                judgment.pullRequest(), judgment.publishNote(), judgment.branch(), shownDiff(judgment), edits,
                evidence);
    }

    /** The stored diff, or a read-only diff of the proposed files when none was stored. */
    private String shownDiff(Judgment judgment) {
        if (judgment.diff() != null) {
            return judgment.diff();
        }
        return this.local.preview(judgment.edits());
    }

    private static FileEditView edit(FileEdit edit) {
        return new FileEditView(edit.path(), edit.content());
    }

    private List<RunLink> links(Predicate<PassView> selected) {
        return this.store.list().stream().filter(selected).map(AdminController::link).toList();
    }

    private static RunLink link(PassView pass) {
        return new RunLink(pass.id(), pass.work().value(), pass.status() == null ? null : pass.status().code(),
                pass.state());
    }

    private List<LevelView> levels(ContextId contextId) {
        Map<Integer, List<PropositionView>> byLevel = new TreeMap<>();
        this.propositions
                .query(PropositionQuery.forContext(contextId).withStatuses(EnumSet.allOf(PropositionStatus.class))
                        .withLimit(200), Instant.now())
                .forEach(proposition -> byLevel.computeIfAbsent(proposition.level(), key -> new ArrayList<>())
                        .add(propositionView(proposition)));
        return byLevel.entrySet().stream().map(level -> new LevelView(level.getKey(), level.getValue())).toList();
    }

    private static EventView event(PassView pass, long sequence, String detail) {
        return new EventView(pass.id(), pass.work().value(), sequence, detail);
    }

    /**
     * The tokens the session has spent across its calls, read from the newest run status, whose memory
     * it is, the newest session projection, and the board, contexts and long-term propositions that
     * session is tied to. The board leaves out the run engine's checkpoints.
     */
    private MemoryAreas memory(WorkId work) {
        List<MemoryEntry> history = this.boards.history(work);
        RunBoard run = new RunBoard(this.boards, this.codec, work);
        Optional<RunState> state = run.state();
        MemoryScope memoryScope = this.scope.withRepository(run.application()
                .filter(locator -> !locator.restricted()).map(ApplicationLocator::value).orElse(null));
        Long sessionGeneration = history.stream().filter(entry -> entry.slice().equals(MemoryId.SESSION_VIEW))
                .map(MemoryEntry::sequence).reduce((older, newer) -> newer).orElse(null);
        Long tokensSpent = state.map(RunState::tokensSpent).orElse(null);
        List<String> sessionContexts = new ArrayList<>(state.map(RunState::contexts).orElse(List.of()));
        for (MemoryEntry entry : history) {
            String producer = entry.producer().toString();
            if (producer.startsWith("source:context:")) {
                String id = producer.substring("source:context:".length());
                if (!sessionContexts.contains(id)) {
                    sessionContexts.add(id);
                }
            }
        }
        List<BoardEntryView> board = history.stream()
                .filter(entry -> !entry.slice().equals(MemoryId.CHECKPOINTS))
                .map(entry -> new BoardEntryView(entry.sequence(), entry.slice().value(), entry.type(),
                        entry.payload(), entry.producer().toString(), entry.hidden()))
                .toList();
        List<ContextArea> areas = new ArrayList<>();
        Map<Integer, List<PropositionView>> byLevel = new TreeMap<>();
        for (String id : sessionContexts) {
            ContextId contextId = new ContextId(id);
            List<ContextEntryView> entries = this.contexts.findById(contextId)
                    .map(context -> context.entries().stream().map(AdminController::contextEntry).toList())
                    .orElse(List.of());
            areas.add(new ContextArea(id, entries));
            this.propositions
                    .query(PropositionQuery.forContext(contextId).withStatuses(EnumSet.allOf(PropositionStatus.class))
                            .withLimit(200), Instant.now())
                    .forEach(proposition -> byLevel.computeIfAbsent(proposition.level(), key -> new ArrayList<>())
                            .add(propositionView(proposition)));
        }
        List<LevelView> levels = byLevel.entrySet().stream()
                .map(level -> new LevelView(level.getKey(), level.getValue())).toList();
        return new MemoryAreas(tokensSpent, new ScopeView(memoryScope.tenant(), memoryScope.factory(),
                memoryScope.project(), memoryScope.repository()), sessionGeneration, sessionContexts, board, areas,
                levels);
    }

    private static ContextEntryView contextEntry(ContextEntry entry) {
        return new ContextEntryView(entry.slice().value(), entry.type(), entry.payload(), entry.producer(),
                entry.origin() == null ? null : entry.origin().toString());
    }

    private static PropositionView propositionView(Proposition proposition) {
        return new PropositionView(proposition.id(), proposition.context().value(), proposition.subject(),
                proposition.text(), proposition.type().name().toLowerCase(), proposition.level(),
                proposition.authority().name().toLowerCase(Locale.ROOT).replace('_', '-'),
                proposition.status().name().toLowerCase());
    }

    public record Overview(Map<String, String> backends, Map<String, Long> runsByState, List<String> meters) {
    }

    public record RunSummary(UUID id, String work, String status, String state, String opened, String metrics,
            MemoryAreas memory) {
    }

    /**
     * The session token total, whose memory it is, and the three memory areas for one work: the board,
     * the contexts that outlive it, and the long-term propositions grouped by level.
     *
     * @param sessionGeneration the board sequence of the newest session projection, the one an agent
     *        reads, or null when the board holds none
     */
    public record MemoryAreas(Long tokensSpent, ScopeView scope, Long sessionGeneration, List<String> sessionContexts,
            List<BoardEntryView> board, List<ContextArea> contexts, List<LevelView> longTerm) {
    }

    /** Whose memory a run's episodes are: the repository is null when its start named none it may read. */
    public record ScopeView(String tenant, String factory, String project, String repository) {
    }

    /** One board entry, hidden ones included. */
    public record BoardEntryView(long sequence, String slice, String type, String payload, String producer,
            boolean hidden) {
    }

    /** One memory context the session draws on, with the entries it holds. */
    public record ContextArea(String id, List<ContextEntryView> entries) {
    }

    /** One entry copied between a context and a board, with the board entry it came from as {@code work#sequence}. */
    public record ContextEntryView(String slice, String type, String payload, String producer, String origin) {
    }

    /** Long-term propositions of one level. Level 0 is drawn from the board; higher levels abstract it. */
    public record LevelView(int level, List<PropositionView> propositions) {
    }

    /** One long-term proposition, with the authority it counts with against a disagreeing one. */
    public record PropositionView(UUID id, String context, String subject, String text, String type, int level,
            String authority, String status) {
    }

    public record TurnView(long sequence, String kind, String agent, Integer attempt, String parentAgent, String model,
            String payload) {
    }

    /** One agent's judgment, including the local branch, the diff, and the files it proposed. */
    public record JudgmentView(String agent, String verdict, String changeKind, String suggestion, String pullRequest,
            String publishNote, String branch, String diff, List<FileEditView> edits) {
    }

    public record RunDetail(RunSummary run, List<TurnView> turns, List<JudgmentView> judgments) {
    }

    public record EventView(UUID passId, String work, long sequence, String detail) {
    }

    /** One suggestion and the conversation stored as the evidence the improvement workflow read. */
    public record ImprovementView(UUID passId, String work, String state, List<String> contexts, String agent,
            String verdict, String changeKind, String suggestion, String pullRequest, String publishNote,
            String branch, String diff, List<FileEditView> edits, List<TurnView> evidence) {
    }

    /** One file a suggestion proposes to write. */
    public record FileEditView(String path, String content) {
    }

    /** The ids that connect passes sharing one work to that work's board and contexts. */
    public record WorkView(String work, MemoryAreas memory, List<RunLink> runs) {
    }

    /**
     * A context, the long-term propositions drawn for it, and the passes whose session includes it.
     *
     * @param version what a typed edit names, or null when the context is not stored
     */
    public record ContextView(String id, String version, List<ContextEntryView> entries, List<LevelView> longTerm,
            List<RunLink> runs) {
    }

    /** A pass id, the work it belongs to, and where that pass stopped. */
    public record RunLink(UUID id, String work, String status, String state) {
    }

    /** A pass, work, context or suggestion the store does not have. */
    static final class NotFound extends RuntimeException {

        NotFound(UUID id) {
            super("No improvement pass " + id);
        }

        NotFound(String message) {
            super(message);
        }
    }
}
