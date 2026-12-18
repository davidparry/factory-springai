package com.davidparry.factory.bench;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import com.davidparry.factory.adapter.improvement.Replay;
import com.davidparry.factory.domain.agent.AgentCatalog;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.RunBudget;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.improvement.ImprovementStore;
import com.davidparry.factory.domain.improvement.ReplayTurn;
import com.davidparry.factory.domain.improvement.TurnKind;
import com.davidparry.factory.domain.longterm.Proposition;
import com.davidparry.factory.domain.longterm.PropositionRepository;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;

/**
 * Runs a workflow agent's case through the agent catalog as a step of a run would: the board,
 * long-term memory and MCP answers seeded first, then one first attempt with the case's own work
 * and context, while a replay pass records the agent's pack, model calls and tool calls.
 */
public final class CatalogRunner {

    /** The types a case can seed the board with, by the codec's names. */
    static final Map<String, Class<?>> SEED_TYPES = Map.of("String", String.class, "ReadinessVerdict",
            ReadinessVerdict.class, "ComponentDraft", ComponentDraft.class, "TaskPlan", TaskPlan.class, "RiskList",
            RiskList.class, "TraceabilityReport", TraceabilityReport.class, "TestRun", TestRun.class, "ScenarioDraft",
            ScenarioDraft.class, "RedTests", RedTests.class);

    /** The ask a seeded catalog derives the requirements this run wrote from. */
    static final String ASK = "REQ-000";

    private static final Pattern CRITERION = Pattern.compile("(?m)^AC-\\d+:.*(?:\\n(?!AC-\\d+:)(?!\\s*$).+)*");

    private final AgentCatalog catalog;

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final PropositionRepository propositions;

    private final ImprovementStore store;

    private final Clock clock;

    private final JsonMapper json;

    private final SyntheticMcpServer mcp;

    private final Path sandbox;

    private final AtomicInteger runs = new AtomicInteger();

    /**
     * @param sandbox the folder the factory's checkouts are in, one folder per work id, where a
     *        case's catalog is written
     */
    public CatalogRunner(AgentCatalog catalog, MemoryStore memory, MemoryCodec codec, PropositionRepository propositions,
            ImprovementStore store, Clock clock, JsonMapper json, SyntheticMcpServer mcp, Path sandbox) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.memory = Objects.requireNonNull(memory, "memory");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.propositions = Objects.requireNonNull(propositions, "propositions");
        this.store = Objects.requireNonNull(store, "store");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.json = Objects.requireNonNull(json, "json");
        this.mcp = Objects.requireNonNull(mcp, "mcp");
        this.sandbox = Objects.requireNonNull(sandbox, "sandbox");
    }

    /** Runs {@code run} once on a work id and a context no other run shares. */
    public CaseRun run(BenchEntry entry, AgentCase run) {
        int number = this.runs.incrementAndGet();
        WorkId work = new WorkId("bench-" + number + "-" + run.id().replaceAll("[^A-Za-z0-9-]", "-"));
        ContextId context = new ContextId("bench-" + number + "-" + entry.id().value());
        Instant started = Instant.now();
        JsonNode output = null;
        StepFailure failure = null;
        String error = null;
        UUID pass = null;
        try {
            seed(entry, run, work, context);
            this.mcp.use(run.mcp());
            Replay.use(this.store);
            pass = this.store.open(work, this.clock.instant());
            Replay.open(pass);
            AgentSession session = new AgentSession(work, RunBudget.unlimited(),
                    AttemptContext.first(StepKey.of(entry.id(), 1)), List.of(context));
            output = this.json.valueToTree(call(entry, entry.inputType(), entry.outputType(), run.input(), session));
        }
        catch (StepFailureException ex) {
            failure = ex.failure();
        }
        catch (RuntimeException ex) {
            error = ex.getClass().getSimpleName() + ": " + ex.getMessage();
        }
        finally {
            Replay.close();
            remove(this.sandbox.resolve(work.value()));
        }
        List<ReplayTurn> turns = pass == null ? List.of() : this.store.turns(pass);
        if (pass != null) {
            this.store.discard(pass);
        }
        return new CaseRun(run, entry.id().value(), output, failure, error, calls(turns), tools(turns),
                this.mcp.calls(), pack(turns, entry.id()), Duration.between(started, Instant.now()));
    }

    private <I, O> O call(BenchEntry entry, Class<I> input, Class<O> output, JsonNode value, AgentSession session) {
        return this.catalog.require(entry.id(), input, output).run(this.json.treeToValue(value, input), session);
    }

    /** Fills the board and long-term memory as the steps before this one, and the people, would. */
    private void seed(BenchEntry entry, AgentCase run, WorkId work, ContextId context) {
        BenchManifest.Seed seed = entry.manifest().seed();
        if (seed != null) {
            String requirements = seed.requirements() == null ? null : run.input().at(seed.requirements()).asString();
            if (requirements != null) {
                append(work, Producer.source("run-intake"), new NewEntry(MemoryId.REQUIREMENTS, "String", requirements));
                if (seed.verdict() != null) {
                    append(work, Producer.agent(AgentId.READINESS.value()),
                            this.codec.entry(MemoryId.DECISIONS, verdict(seed.verdict(), requirements)));
                }
            }
            if (seed.draft() != null) {
                attempt(work, AgentId.DESIGN_COMPONENTS,
                        this.json.treeToValue(run.input().at(seed.draft()), ComponentDraft.class));
            }
            if (seed.facts() != null) {
                append(work, RunBoard.COORDINATOR, this.codec.entry(MemoryId.PROJECT,
                        this.json.treeToValue(run.input().at(seed.facts()), ProjectFacts.class)));
            }
            if (seed.written() != null) {
                catalogs(work, List.of(this.json.treeToValue(run.input().at(seed.written()), SpecRequirement[].class)));
            }
        }
        for (AgentCase.BoardSeed board : run.board()) {
            Class<?> type = SEED_TYPES.get(board.type() == null ? "String" : board.type());
            Object value = type == String.class ? board.value().asString() : this.json.treeToValue(board.value(), type);
            if (board.attempt() != null) {
                attempt(work, new AgentId(board.attempt()), value);
            }
            else {
                append(work, producer(board.producer()).orElse(Producer.human()),
                        this.codec.entry(new MemoryId(board.slice()), value));
            }
        }
        for (AgentCase.LongTermSeed fact : run.longTerm()) {
            this.propositions.save(Proposition.stated(context, fact.subject(), fact.text(), fact.type(),
                    fact.confidence(), fact.importance(), 0.0, fact.pinned(), null, "agent-bench",
                    this.clock.instant()));
        }
    }

    /**
     * Leaves each repository's checkout with the catalog the catalog step would have: one ask, and
     * under it the requirements this run wrote, with the asks line on the board that names it.
     */
    private void catalogs(WorkId work, List<SpecRequirement> written) {
        Map<String, List<SpecRequirement>> repositories = new LinkedHashMap<>();
        written.forEach(requirement -> repositories.computeIfAbsent(requirement.repository(), name -> new ArrayList<>())
                .add(requirement));
        List<String> asks = new ArrayList<>();
        repositories.forEach((repository, requirements) -> {
            ObjectNode document = this.json.createObjectNode().put("project", repository);
            ArrayNode entries = document.putArray("requirements");
            ArrayNode derived = entries.addObject().put("id", ASK).put("type", "ask_requirement")
                    .put("request", "Seeded by the agent bench.").putArray("derived");
            for (SpecRequirement requirement : requirements) {
                derived.add(requirement.id());
                ArrayNode criteria = entries.addObject().put("id", requirement.id()).put("title", requirement.title())
                        .putArray("acceptanceCriteria");
                requirement.criteria().forEach(criteria::add);
            }
            Path catalog = this.sandbox.resolve(work.value()).resolve(repository).resolve("requirements")
                    .resolve("requirements.json");
            try {
                Files.createDirectories(catalog.getParent());
                Files.writeString(catalog, this.json.writeValueAsString(document));
            }
            catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
            asks.add(repository + " " + ASK);
        });
        append(work, RunBoard.COORDINATOR, new NewEntry(MemoryId.ASKS, "String", String.join("\n", asks)));
    }

    private static void remove(Path folder) {
        if (!Files.exists(folder)) {
            return;
        }
        try (Stream<Path> files = Files.walk(folder)) {
            for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(file);
            }
        }
        catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private void attempt(WorkId work, AgentId agent, Object output) {
        StepAttempt succeeded = StepAttempt.succeeded(AttemptContext.first(StepKey.of(agent, 1)), agent,
                this.codec.typeOf(output.getClass()), this.codec.encode(output));
        append(work, Producer.agent(agent.value()), this.codec.entry(MemoryId.ATTEMPTS, succeeded));
    }

    private void append(WorkId work, Producer producer, NewEntry entry) {
        this.memory.append(work, this.memory.head(work), producer, List.of(entry));
    }

    /** The verdict readiness would have posted on {@code requirements}: a READY one cites every criterion. */
    static ReadinessVerdict verdict(ReadinessStatus status, String requirements) {
        List<String> criteria = new ArrayList<>();
        Matcher found = CRITERION.matcher(requirements);
        while (found.find()) {
            criteria.add(found.group().replaceAll("\\s+", " ").strip());
        }
        boolean ready = status == ReadinessStatus.READY;
        return new ReadinessVerdict(status, ready ? 0.95 : 0.4, ready ? List.of() : List.of("an open question"),
                ready ? criteria : List.of(), "Seeded by the agent bench from the requirements' criteria.");
    }

    /** {@code human}, {@code agent:<id>} or {@code source:<name>}. */
    static Optional<Producer> producer(String text) {
        if (text == null || text.equals("human")) {
            return Optional.of(Producer.human());
        }
        if (text.startsWith("agent:") && text.length() > "agent:".length()) {
            return Optional.of(Producer.agent(text.substring("agent:".length())));
        }
        if (text.startsWith("source:") && text.length() > "source:".length()) {
            return Optional.of(Producer.source(text.substring("source:".length())));
        }
        return Optional.empty();
    }

    private static List<CaseRun.ModelCall> calls(List<ReplayTurn> turns) {
        List<CaseRun.ModelCall> calls = new ArrayList<>();
        for (ReplayTurn turn : turns) {
            if (turn.kind() != TurnKind.MODEL) {
                continue;
            }
            String payload = turn.payload();
            int reply = payload.indexOf("\nreply:\n");
            String prompt = reply < 0 ? payload : payload.substring("prompt:\n".length(), reply);
            calls.add(new CaseRun.ModelCall(turn.agent(), turn.model(), prompt,
                    reply < 0 ? "" : payload.substring(reply + "\nreply:\n".length())));
        }
        return calls;
    }

    private static List<CaseRun.ToolCall> tools(List<ReplayTurn> turns) {
        List<CaseRun.ToolCall> tools = new ArrayList<>();
        for (ReplayTurn turn : turns) {
            if (turn.kind() == TurnKind.TOOL) {
                String payload = turn.payload();
                int raw = payload.indexOf("\nraw:\n");
                tools.add(new CaseRun.ToolCall(turn.agent(), turn.model(),
                        raw < 0 ? payload : payload.substring("input:\n".length(), raw)));
            }
        }
        return tools;
    }

    private static String pack(List<ReplayTurn> turns, AgentId agent) {
        return turns.stream().filter(turn -> turn.kind() == TurnKind.PACK && agent.value().equals(turn.agent()))
                .map(ReplayTurn::payload).findFirst().orElse("");
    }
}
