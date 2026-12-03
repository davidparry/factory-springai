package com.davidparry.factory.admin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.core.Context;
import com.embabel.agent.spi.ContextRepository;
import com.embabel.dice.proposition.PropositionRepository;

import com.davidparry.factory.adapter.improvement.LocalChanges;
import com.davidparry.factory.backend.BackendSelection;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.PassView;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.Runs;
import com.davidparry.factory.observability.AppMeters;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * The admin API for the factory: passes, their replay, and the judgments and pull requests that
 * came out of them. A work's memory is read from Embabel: its run's process and blackboard, the
 * Embabel contexts it read, and the DICE propositions those contexts hold. Metrics are read from
 * this process. Nothing here links to Grafana.
 */
@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })
public class AdminController {

    private final ImprovementStore store;

    private final Environment environment;

    private final MeterRegistry meters;

    static final String EMBABEL_METERS = "embabel.";

    private final Runs runs;

    private final ContextRepository contexts;

    private final MemoryViews views;

    private final LocalChanges local;

    public AdminController(ImprovementStore store, Environment environment, MeterRegistry meters, Runs runs,
            ContextRepository contexts, PropositionRepository propositions, JsonMapper json, LocalChanges local) {
        this.store = store;
        this.environment = environment;
        this.meters = meters;
        this.runs = runs;
        this.contexts = contexts;
        this.views = new MemoryViews(json, propositions);
        this.local = local;
    }

    /** Backends, pass counts, and the factory's {@code app.ai} and Embabel's meters this process is publishing. */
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
                .filter(name -> name.startsWith(AppMeters.PREFIX) || name.startsWith(EMBABEL_METERS))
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
            List<String> contexts = sessionContexts(pass.work());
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

    /** The run's blackboard and the passes that share one work id. */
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

    /** One context, its long-term propositions, and the passes whose session includes it. */
    @GetMapping("/contexts/{id}")
    public ContextView context(@PathVariable String id) {
        String context = new ContextId(id).value();
        List<RunLink> runs = links(pass -> sessionContexts(pass.work()).contains(context));
        Context stored = this.contexts.findById(context);
        List<LevelView> levels = this.views.levels(List.of(context));
        if (stored == null && runs.isEmpty() && levels.isEmpty()) {
            throw new NotFound("No context " + id);
        }
        return new ContextView(context, this.views.entries(stored), levels, runs);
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

    private static EventView event(PassView pass, long sequence, String detail) {
        return new EventView(pass.id(), pass.work().value(), sequence, detail);
    }

    /**
     * The tokens the run has spent, read from its process, and the blackboard, contexts and
     * long-term propositions it is tied to. A work without a run has none of them.
     */
    private MemoryAreas memory(WorkId work) {
        Optional<RunState> state = this.runs.state(work);
        List<String> sessionContexts = state.map(RunState::contexts).orElse(List.of());
        List<BoardEntryView> board = this.views.board(this.runs.board(work).orElse(List.of()));
        List<ContextArea> areas = sessionContexts.stream()
                .map(id -> new ContextArea(id, this.views.entries(this.contexts.findById(id))))
                .toList();
        return new MemoryAreas(state.map(RunState::tokensSpent).orElse(null), sessionContexts, board, areas,
                this.views.levels(sessionContexts));
    }

    /** The memory contexts the run on {@code work} read and promotes to. */
    private List<String> sessionContexts(WorkId work) {
        return this.runs.state(work).map(RunState::contexts).orElse(List.of());
    }

    public record Overview(Map<String, String> backends, Map<String, Long> runsByState, List<String> meters) {
    }

    public record RunSummary(UUID id, String work, String status, String state, String opened, String metrics,
            MemoryAreas memory) {
    }

    /**
     * The run's token total and the three memory areas for one work: its blackboard, the contexts
     * that outlive it, and the long-term propositions grouped by level.
     */
    public record MemoryAreas(Long tokensSpent, List<String> sessionContexts, List<BoardEntryView> board,
            List<ContextArea> contexts, List<LevelView> longTerm) {
    }

    /**
     * One object the run's blackboard shows. Embabel leaves hidden objects out of what a process
     * sees, so {@code hidden} is always {@code false}.
     */
    public record BoardEntryView(long sequence, String slice, String type, String payload, String producer,
            boolean hidden) {
    }

    /** One memory context the run draws on, with the objects it holds. */
    public record ContextArea(String id, List<ContextEntryView> entries) {
    }

    /** One object a context holds. */
    public record ContextEntryView(String slice, String type, String payload, String producer) {
    }

    /** Long-term propositions of one level. Level 0 is drawn from runs; higher levels are DICE's abstractions of it. */
    public record LevelView(int level, List<PropositionView> propositions) {
    }

    /** One DICE proposition, its status in lower case. */
    public record PropositionView(String id, String context, String subject, String text, String type, int level,
            String status) {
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

    /** The ids that connect passes sharing one work to that work's blackboard and contexts. */
    public record WorkView(String work, MemoryAreas memory, List<RunLink> runs) {
    }

    /** A context, the long-term propositions drawn for it, and the passes whose session includes it. */
    public record ContextView(String id, List<ContextEntryView> entries, List<LevelView> longTerm, List<RunLink> runs) {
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
