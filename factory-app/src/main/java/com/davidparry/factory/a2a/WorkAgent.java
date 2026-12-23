package com.davidparry.factory.a2a;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.a2aproject.sdk.spec.Artifact;
import org.a2aproject.sdk.spec.DataPart;
import org.a2aproject.sdk.spec.Part;
import org.a2aproject.sdk.spec.TextPart;
import org.jspecify.annotations.Nullable;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.InteractionRequiredException;
import org.springframework.ai.agent.RunException;
import org.springframework.ai.agent.RunHook;
import org.springframework.ai.agent.a2a.server.ConvertingAgent;
import org.springframework.ai.agent.checkpoint.CheckpointFeature;
import org.springframework.ai.agent.checkpoint.CheckpointStore;
import org.springframework.ai.agent.graph.GraphAgent;
import org.springframework.ai.agent.graph.builtins.AgentNodes;
import org.springframework.ai.graph.Graph;
import org.springframework.ai.graph.Node;
import org.springframework.core.ParameterizedTypeReference;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.delivery.DeliveryBuild;
import com.davidparry.factory.domain.delivery.DeliveryReview;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.run.HumanRequest;
import com.davidparry.factory.domain.run.IntakeMessage;
import com.davidparry.factory.domain.run.IntakePump;
import com.davidparry.factory.domain.run.RecordedAttempt;
import com.davidparry.factory.domain.run.RiskTier;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunState;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.testing.ArchitectureReview;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.TestSetupPlan;

import tools.jackson.databind.json.JsonMapper;

/**
 * The factory as an agent an A2A task drives. The task's context id is the work id. A graph of two
 * nodes carries the task: {@code intake} delivers the first message through the {@link IntakePump},
 * as {@code POST /api/runs} does, and {@code drive} reports where the run stopped. A run waiting for
 * answers interrupts the task with the readiness verdict's questions, and the reply is appended as
 * prior-qa before the next pass. A run waiting for a person interrupts it with the request's kind,
 * step and expiry; a reply then only drives another pass, since the person decides on the request's
 * link page. A completed run answers with an artifact for each design step's newest round, the design
 * review's among them, with any findings a person let stand, then for each testing step's newest
 * round: the recipes the setup applied, the scenarios, the tests and stubs with the run the factory
 * made of them, and the architecture review, with any findings a person let stand. A newly verified
 * delivery also returns the observed production edits, independent judgment, build evidence and
 * final architecture review. Any other end fails the task.
 *
 * <p>A message's text is the requirements, or the answers. A data part may name the {@code owner},
 * the {@code riskTier}, the memory {@code contexts}, the {@code application} locator and the
 * contexts to {@code publishTo} of a start.
 * A message to work whose run has started answers it, so a new task can carry on with work an
 * earlier task began.
 */
final class WorkAgent {

    static final String INTAKE = "intake";

    static final String DRIVE = "drive";

    private static final ParameterizedTypeReference<String> REPLY = new ParameterizedTypeReference<>() {
    };

    private static final Map<AgentId, Class<?>> DESIGN = designOutputs();

    private final IntakePump intake;

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final JsonMapper json;

    private WorkAgent(IntakePump intake, MemoryStore memory, MemoryCodec codec, JsonMapper json) {
        this.intake = intake;
        this.memory = memory;
        this.codec = codec;
        this.json = json;
    }

    /**
     * The agent, saving its place in {@code checkpoints} after each node so a reply resumes at
     * {@code drive}. A failed task's checkpoint is deleted, since the task takes no more messages.
     */
    static Agent<List<Part<?>>, List<Artifact>> of(IntakePump intake, MemoryStore memory, MemoryCodec codec,
            JsonMapper json, CheckpointStore checkpoints) {
        WorkAgent work = new WorkAgent(intake, memory, codec, json);
        Node<Start, Pass> intakeNode = node(INTAKE, Start.class, Pass.class, work::intake);
        Node<Pass, Design> driveNode = node(DRIVE, Pass.class, Design.class, work::drive);
        Graph<Start, Design> graph = Graph.builder().inputType(Start.class).outputType(Design.class).build(each -> {
            each.edge(each.start, intakeNode);
            each.edge(intakeNode, driveNode);
            each.edge(driveNode, each.end);
        });
        return ConvertingAgent.builder(GraphAgent.builder(graph).build())
            .enable(new CheckpointFeature(checkpoints))
            .hook(new RunHook() {
                @Override
                public void onRunFailure(RunException error, ExecutionContext context) {
                    checkpoints.delete(context.getRunId());
                }
            })
            .inputConverter(WorkAgent::start)
            .resumeValueConverter((parts, context) -> text(parts))
            .interruptionPayloadConverter(WorkAgent::ask)
            .outputConverter(work::artifacts)
            .build();
    }

    /** Starts the work, or answers it when its run has started, and runs one pass. */
    Pass intake(Start start, ExecutionContext context) {
        WorkId work = new WorkId(context.getRunId().sessionId());
        return pass(work, deliver(work, start.text(), start));
    }

    /**
     * Where the pass stopped. On a reply, the reply is delivered first and another pass runs. A wait
     * interrupts the task, a completed run returns its design, and any other end fails the task.
     */
    Design drive(Pass pass, ExecutionContext context) {
        WorkId work = new WorkId(pass.work());
        String reply = context.consumeResumeValue(REPLY);
        Pass now = reply == null ? pass : pass(work, deliver(work, reply, Start.REPLY));
        RunBoard board = new RunBoard(this.memory, this.codec, work);
        return switch (now.status()) {
            case WAITING -> throw new InteractionRequiredException(waiting(board, now), context.getRunId(),
                    context.getPath() + DRIVE);
            case COMPLETED -> design(board);
            default -> throw new RunEnded(now);
        };
    }

    private IntakeMessage deliver(WorkId work, String text, Start start) {
        RunBoard board = new RunBoard(this.memory, this.codec, work);
        Optional<RunState> state = board.state();
        if (state.isEmpty()) {
            return new IntakeMessage(work, IntakeMessage.Kind.START, text, start.contexts(), start.owner(),
                    RiskTier.parse(start.riskTier()).orElse(null), start.application(), start.publishTo());
        }
        boolean answers = state.get().status() == RunStatus.WAITING && openRequest(board).isEmpty();
        return new IntakeMessage(work, IntakeMessage.Kind.ANSWER, answers ? text : "", List.of());
    }

    private Pass pass(WorkId work, IntakeMessage message) {
        RunState state = this.intake.accept(message).state();
        return new Pass(work.value(), state.status(), state.reason());
    }

    private static Optional<HumanRequest> openRequest(RunBoard board) {
        List<HumanRequest> requests = board.humanRequests();
        if (requests.isEmpty() || board.decision(requests.getLast().id()).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(requests.getLast());
    }

    private static Waiting waiting(RunBoard board, Pass pass) {
        Optional<HumanRequest> open = openRequest(board);
        if (open.isPresent()) {
            HumanRequest request = open.get();
            return new Waiting(pass.work(), pass.reason(), List.of(), new Person(request.review(), request.kind(),
                    request.step(), Instant.ofEpochMilli(request.expiresAtMillis()).toString()));
        }
        return new Waiting(pass.work(), pass.reason(), questions(board), null);
    }

    /** The newest readiness verdict's missing items, which a run waiting for answers asks about. */
    private static List<String> questions(RunBoard board) {
        return IntStream.iterate(1, round -> round + 1)
            .mapToObj(round -> board.succeeded(StepKey.of(AgentId.READINESS, round)))
            .takeWhile(Optional::isPresent)
            .map(Optional::get)
            .reduce((older, newer) -> newer)
            .map(verdict -> board.output(verdict, ReadinessVerdict.class).missing())
            .orElse(List.of());
    }

    static Design design(RunBoard board) {
        List<Output> outputs = new ArrayList<>();
        DESIGN.forEach((agent, type) -> newest(board, agent)
            .ifPresent(attempt -> outputs.add(new Output(agent.value(), board.output(attempt, type)))));
        return new Design(outputs);
    }

    /** The success of {@code agent}'s newest round that no person sent back, since the review can send a step back. */
    private static Optional<RecordedAttempt> newest(RunBoard board, AgentId agent) {
        return board.attempts().stream()
            .filter(recorded -> recorded.attempt().agent().equals(agent.value()))
            .map(recorded -> board.succeeded(new StepKey(recorded.attempt().step())))
            .flatMap(Optional::stream)
            .reduce((older, newer) -> newer);
    }

    private static Start start(List<Part<?>> parts, ExecutionContext context) {
        Map<?, ?> options = options(parts);
        String tier = string(options.get("riskTier"));
        if (tier != null && RiskTier.parse(tier).isEmpty()) {
            throw new IllegalArgumentException("A risk tier is low, medium or high");
        }
        return new Start(text(parts), names(options.get("contexts")), string(options.get("owner")), tier,
                string(options.get("application")), names(options.get("publishTo")));
    }

    private static List<String> names(@Nullable Object value) {
        return value instanceof List<?> listed ? listed.stream().map(String::valueOf).toList() : List.of();
    }

    private static Map<?, ?> options(List<Part<?>> parts) {
        for (Part<?> part : parts) {
            if (part instanceof DataPart data && data.data() instanceof Map<?, ?> options) {
                return options;
            }
        }
        return Map.of();
    }

    private static String text(List<Part<?>> parts) {
        return parts.stream()
            .filter(TextPart.class::isInstance)
            .map(part -> ((TextPart) part).text())
            .collect(Collectors.joining("\n"));
    }

    private static @Nullable String string(@Nullable Object value) {
        return value == null ? null : value.toString();
    }

    private static List<Part<?>> ask(Object payload, ExecutionContext context) {
        Waiting waiting = (Waiting) payload;
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("work", waiting.work());
        data.put("status", RunStatus.WAITING.code());
        data.put("reason", waiting.reason());
        String text;
        Person person = waiting.person();
        if (person == null) {
            data.put("questions", waiting.questions());
            text = waiting.questions().isEmpty() ? "The requirements need answers before design."
                    : "The requirements need answers before design: " + String.join("; ", waiting.questions());
        }
        else {
            data.put("request", Map.of("kind", person.kind(), "step", person.step(), "expiresAt", person.expiresAt()));
            text = "Waiting for a person to " + (person.review() ? "review " : "decide on the failure of ")
                    + person.step() + ", on the request's page.";
        }
        return List.of(new TextPart(text), new DataPart(data));
    }

    private List<Artifact> artifacts(Design design, ExecutionContext context) {
        return design.outputs().stream()
            .map(output -> Artifact.builder()
                .artifactId(output.step())
                .name(output.step())
                .parts(new DataPart(this.json.convertValue(output.value(), Map.class)))
                .build())
            .toList();
    }

    private static <I, O> Node<I, O> node(String name, Class<I> in, Class<O> out,
            BiFunction<I, ExecutionContext, O> action) {
        return AgentNodes.builder(name).inputType(in).outputType(out).action(action).build();
    }

    private static Map<AgentId, Class<?>> designOutputs() {
        Map<AgentId, Class<?>> outputs = new LinkedHashMap<>();
        outputs.put(AgentId.DESIGN_COMPONENTS, ComponentDraft.class);
        outputs.put(AgentId.DESIGN_RISKS, RiskList.class);
        outputs.put(AgentId.DESIGN_TASK_PLAN, TaskPlan.class);
        outputs.put(AgentId.TRACEABILITY, TraceabilityReport.class);
        outputs.put(AgentId.ARCHITECTURE_DESIGN_REVIEW, DesignReview.class);
        outputs.put(AgentId.DESIGN_TECHNICAL, TechnicalDesign.class);
        outputs.put(AgentId.TESTS_SETUP, TestSetupPlan.class);
        outputs.put(AgentId.TESTS_SCENARIOS, ScenarioDraft.class);
        outputs.put(AgentId.TESTS_UNIT, RedTests.class);
        outputs.put(AgentId.ARCHITECTURE_REVIEW, ArchitectureReview.class);
        outputs.put(AgentId.DEVELOPMENT_IMPLEMENT, DevelopmentDraft.class);
        outputs.put(AgentId.DEVELOPMENT_VALIDATE, DeliveryReview.class);
        outputs.put(AgentId.BUILD_CHECK, DeliveryBuild.class);
        outputs.put(AgentId.ARCHITECTURE_DELIVERY_REVIEW, DeliveryReview.class);
        return outputs;
    }

    /**
     * The first message: the requirements, and the start's owner, tier, contexts, application
     * locator and contexts to publish to if it names them.
     */
    record Start(String text, List<String> contexts, @Nullable String owner, @Nullable String riskTier,
            @Nullable String application, List<String> publishTo) {

        /** A reply, which carries none of the start's fields. */
        Start(String text, List<String> contexts, @Nullable String owner, @Nullable String riskTier) {
            this(text, contexts, owner, riskTier, null, List.of());
        }

        static final Start REPLY = new Start("", List.of(), null, null);
    }

    /** Where a pass left the run. */
    record Pass(String work, RunStatus status, @Nullable String reason) {
    }

    /** What a waiting task asks: the questions of a run waiting for answers, or the person it waits on. */
    record Waiting(String work, @Nullable String reason, List<String> questions, @Nullable Person person) {
    }

    /** The open request a run waits on, without its page or its link. */
    record Person(boolean review, String kind, String step, String expiresAt) {
    }

    /** A completed run's design: the output of each design and testing step that succeeded, by the step's agent id. */
    record Design(List<Output> outputs) {
    }

    record Output(String step, Object value) {
    }

    /**
     * A run that ended other than completed, which fails its task. Its message names the work, the
     * status and the reason, never the requirements, and it has no stack trace: it is an outcome.
     */
    static final class RunEnded extends RuntimeException {

        RunEnded(Pass pass) {
            super("Run " + pass.work() + " ended " + pass.status().code()
                    + (pass.reason() == null ? "" : " (" + pass.reason() + ")"), null, false, false);
        }
    }
}
