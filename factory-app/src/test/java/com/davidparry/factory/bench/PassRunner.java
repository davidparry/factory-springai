package com.davidparry.factory.bench;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.embabel.agent.api.tool.ToolCallContext;
import com.embabel.agent.core.Agent;
import com.embabel.agent.core.AgentPlatform;
import com.embabel.agent.core.AgentProcess;
import com.embabel.agent.core.Blackboard;
import com.embabel.agent.core.EarlyTerminationPolicy;
import com.embabel.agent.core.ProcessOptions;
import com.embabel.agent.core.support.InMemoryBlackboard;
import com.embabel.dice.proposition.EntityMention;
import com.embabel.dice.proposition.MentionRole;
import com.embabel.dice.proposition.Proposition;
import com.embabel.dice.proposition.PropositionRepository;
import com.embabel.dice.proposition.PropositionStatus;

import com.davidparry.factory.adapter.pass.FactoryPass;
import com.davidparry.factory.adapter.pass.PriorAnswer;
import com.davidparry.factory.adapter.pass.RunStart;
import com.davidparry.factory.adapter.pass.Stage;
import com.davidparry.factory.adapter.pass.WorkIdProcessIds;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessStatus;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.domain.run.HumanDecision;

/**
 * Runs a case of a factory pass's step as that step of a run: a {@code factory-pass} process is
 * made on a blackboard that holds what the steps before it and the people wrote, at the stage that
 * runs the step, with the case's propositions in its long-term context and the synthetic MCP
 * server answering as the case says. The process runs that one action, and the step's newest try is
 * what the case produced.
 */
public final class PassRunner {

    /** The slice of a person's earlier answers. */
    static final String PRIOR_QA = "prior-qa";

    /** The slice of a person's decision notes. */
    static final String DECISIONS = "decisions";

    static final Set<String> SLICES = Set.of(PRIOR_QA, DECISIONS);

    /** The types a case can seed the board with, by their simple names. */
    static final Map<String, Class<?>> SEED_TYPES = Map.of("String", String.class, "ReadinessVerdict",
            ReadinessVerdict.class, "ComponentDraft", ComponentDraft.class, "TaskPlan", TaskPlan.class, "RiskList",
            RiskList.class, "TraceabilityReport", TraceabilityReport.class);

    /** The run's first action, which a blackboard that is already at a step has had. */
    static final String BEGUN = "hasRun_" + FactoryPass.class.getName() + ".begin";

    private static final Pattern CRITERION = Pattern.compile("(?m)^AC-\\d+:.*(?:\\n(?!AC-\\d+:)(?!\\s*$).+)*");

    private final AgentPlatform platform;

    private final PropositionRepository propositions;

    private final BenchEvents events;

    private final SyntheticMcpServer mcp;

    private final JsonMapper json;

    private final Clock clock;

    private final AtomicInteger runs = new AtomicInteger();

    public PassRunner(AgentPlatform platform, PropositionRepository propositions, BenchEvents events,
            SyntheticMcpServer mcp, JsonMapper json, Clock clock) {
        this.platform = Objects.requireNonNull(platform, "platform");
        this.propositions = Objects.requireNonNull(propositions, "propositions");
        this.events = Objects.requireNonNull(events, "events");
        this.mcp = Objects.requireNonNull(mcp, "mcp");
        this.json = Objects.requireNonNull(json, "json");
        this.clock = Objects.requireNonNull(clock, "clock");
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
        BenchEvents.Watch watch = this.events.watch(work.value(), entry.id().value());
        try {
            this.mcp.use(run.mcp());
            remember(run, context);
            AgentProcess process = this.platform.createAgentProcess(agent(), options(work, board(entry, run, context)),
                    Map.of());
            RuntimeException thrown = null;
            try {
                process.run();
            }
            catch (RuntimeException ex) {
                thrown = ex;
            }
            StepAttempt attempt = null;
            for (StepAttempt tried : process.objectsOfType(StepAttempt.class)) {
                if (tried.step().equals(StepKey.of(entry.id(), 1).value())) {
                    attempt = tried;
                }
            }
            if (attempt == null) {
                error = entry.id() + " never ran: the pass ended " + process.getStatus()
                        + (thrown == null ? "" : " with " + thrown.getClass().getSimpleName() + ": " + thrown.getMessage());
            }
            else if (attempt.succeeded()) {
                output = this.json.readTree(attempt.output());
            }
            else {
                failure = attempt.failure();
            }
        }
        catch (RuntimeException ex) {
            error = ex.getClass().getSimpleName() + ": " + ex.getMessage();
        }
        finally {
            this.events.stop(work.value());
        }
        return new CaseRun(run, entry.id().value(), output, failure, error, watch.calls(), watch.tools(),
                this.mcp.calls(), entry.opening(), Duration.between(started, Instant.now()));
    }

    /**
     * The blackboard a run has when it reaches {@code entry}'s step: the requirements, the verdict and
     * draft the manifest seeds, the case's board, the context the run draws on, and the step's stage.
     */
    private Blackboard board(BenchEntry entry, AgentCase run, ContextId context) {
        Blackboard board = new InMemoryBlackboard();
        BenchManifest.Seed seed = entry.manifest().seed();
        String requirements = seed == null || seed.requirements() == null ? run.input().path("text").asString("")
                : run.input().at(seed.requirements()).asString("");
        board.addObject(new RequirementsDocument(requirements));
        board.addObject(new RunStart(this.clock.millis(), List.of(context.value()),
                com.davidparry.factory.testsupport.PassReplies.application()));
        if (seed != null && seed.verdict() != null) {
            attempt(board, AgentId.READINESS, verdict(seed.verdict(), requirements));
        }
        if (seed != null && seed.draft() != null) {
            attempt(board, AgentId.DESIGN_COMPONENTS,
                    this.json.treeToValue(run.input().at(seed.draft()), ComponentDraft.class));
        }
        int decisions = 0;
        for (AgentCase.BoardSeed entrySeed : run.board()) {
            Class<?> type = SEED_TYPES.get(entrySeed.type() == null ? "String" : entrySeed.type());
            Object value = type == String.class ? entrySeed.value().asString()
                    : this.json.treeToValue(entrySeed.value(), type);
            if (entrySeed.attempt() != null) {
                attempt(board, new AgentId(entrySeed.attempt()), value);
            }
            else if (PRIOR_QA.equals(entrySeed.slice())) {
                board.addObject(answer(entrySeed.producer(), String.valueOf(value)));
            }
            else {
                board.addObject(new HumanDecision("bench-decision-" + ++decisions, StepKey.of(AgentId.READINESS, 1)
                        .value(), "proceed", String.valueOf(value), "{}", this.clock.millis(), "", ""));
            }
        }
        board.addObject(entry.id().equals(AgentId.READINESS) ? new Stage.Judging(1) : new Stage.Designing(entry.id()));
        board.setCondition(BEGUN, true);
        return board;
    }

    /** The case's propositions, in the run's long-term context. */
    private void remember(AgentCase run, ContextId context) {
        Instant now = this.clock.instant();
        for (AgentCase.LongTermSeed fact : run.longTerm()) {
            this.propositions.save(Proposition.create(UUID.randomUUID().toString(), context.value(), fact.text(),
                    List.of(new EntityMention(fact.subject(), "Topic", null, MentionRole.SUBJECT, Map.of())),
                    fact.confidence(), 0.0, fact.importance(), "agent-bench", List.of(), now, now, now,
                    PropositionStatus.ACTIVE, 0));
        }
    }

    private void attempt(Blackboard board, AgentId agent, Object output) {
        board.addObject(StepAttempt.succeeded(StepKey.of(agent, 1), agent, 1, output.getClass().getName(),
                this.json.writeValueAsString(output), "agent-bench"));
        board.addObject(output);
    }

    private ProcessOptions options(WorkId work, Blackboard board) {
        return new ProcessOptions()
                .withToolCallContext(ToolCallContext.of(Map.of(WorkIdProcessIds.WORK, work.value())))
                .withBlackboard(board)
                .withAdditionalEarlyTerminationPolicy(EarlyTerminationPolicy.maxActions(1));
    }

    private Agent agent() {
        return this.platform.agents().stream().filter(agent -> FactoryPass.NAME.equals(agent.getName())).findFirst()
                .orElseThrow(() -> new IllegalStateException("The " + FactoryPass.NAME + " agent is not deployed"));
    }

    /** {@code human} or {@code context:<id>}, the people and the contexts an earlier answer comes from. */
    static boolean producer(String text) {
        return text == null || text.equals("human")
                || text.startsWith("context:") && text.length() > "context:".length();
    }

    private static PriorAnswer answer(String producer, String text) {
        return producer == null || producer.equals("human") ? PriorAnswer.person(text)
                : PriorAnswer.copied(new ContextId(producer.substring("context:".length())), text);
    }

    /** The verdict readiness would have reached on {@code requirements}: a READY one cites every criterion. */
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
}
