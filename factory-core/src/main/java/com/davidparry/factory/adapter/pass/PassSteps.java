package com.davidparry.factory.adapter.pass;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import com.embabel.agent.api.common.OperationContext;
import com.embabel.agent.api.common.PromptRunner;
import com.embabel.agent.api.tool.ToolControlFlowSignal;
import com.embabel.agent.core.ActionException;
import com.embabel.agent.core.Blackboard;
import com.embabel.agent.core.LlmInvocation;

import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.screen.InputScreen;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AskCondition;
import com.davidparry.factory.domain.agent.AskRule;
import com.davidparry.factory.domain.agent.HumanOutcome;
import com.davidparry.factory.domain.agent.HumanRules;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.agent.TryLimit;
import com.davidparry.factory.domain.design.ApplicationSurvey;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.RiskList;
import com.davidparry.factory.domain.design.TaskPlan;
import com.davidparry.factory.domain.design.TechnicalDesign;
import com.davidparry.factory.domain.design.TechnicalDesignDocument;
import com.davidparry.factory.domain.design.TraceabilityReport;
import com.davidparry.factory.domain.readiness.ReadinessGuard;
import com.davidparry.factory.domain.readiness.ReadinessVerdict;
import com.davidparry.factory.domain.readiness.RequirementsDocument;
import com.davidparry.factory.domain.run.HumanDecision;

/**
 * What each stage of a run does. The screen reads every text a person or a context put on the
 * blackboard; the readiness agent judges the requirements round by round; the design agents run in
 * order, each on what the one before wrote.
 *
 * <p>A step's try asks Embabel for the agent's object through its pack's Jinja template, on the model
 * its role resolves to, with what its pack reads from long-term memory. Each try is recorded as a
 * {@link StepAttempt}. A failed try is sorted into a
 * failure class: a pack's {@code tries} rule asks a person once it holds; a fatal failure, or failures
 * in a row reaching {@code max-tries}, end the step, at the pack's {@code failed} rule when it has one;
 * any other failure is thrown for Embabel's action retry to try again after its backoff. So is a fatal
 * failure that put the try's model on cooldown, such as a refused key, while the agent's role has
 * another model to try. A successful try a review rule matches waits for a person before the run goes
 * on.
 */
public final class PassSteps {

    /** The design steps, in the order they run. */
    static final List<AgentId> DESIGN = List.of(AgentId.DESIGN_COMPONENTS, AgentId.DESIGN_RISKS,
            AgentId.DESIGN_TASK_PLAN, AgentId.TRACEABILITY, AgentId.DESIGN_TECHNICAL);

    /** The reasons a try fails for that are a guardrail firing, rather than the model or provider failing. */
    static final List<ReasonCode> GUARDRAILS = List.of(ReasonCode.TRACEABILITY, ReasonCode.TOOL_LIMIT,
            ReasonCode.TOOL_MINIMUM, ReasonCode.MCP_UNVERIFIED, ReasonCode.CONTEXT_BUDGET, ReasonCode.BUDGET);

    static final String CLARIFICATION_ROUNDS = "clarification-rounds";

    static final String CONSECUTIVE_FAILURES = "consecutive-failures";

    static final String UNKNOWN_VERDICT = "unknown-verdict";

    private final AgentPacks packs;

    private final InputScreen screen;

    private final PassSettings settings;

    private final PassLimits limits;

    private final HumanRequests requests;

    private final StepModels models;

    private final StepMemory memory;

    private final StepTools tools;

    private final JsonMapper json;

    private final Clock clock;

    private final PassListener listener;

    private final ReadinessGuard readiness = new ReadinessGuard();

    private final ApplicationSources applications = new ApplicationSources();

    public PassSteps(AgentPacks packs, InputScreen screen, PassSettings settings, PassLimits limits,
            HumanRequests requests, StepModels models, StepMemory memory, StepTools tools, JsonMapper json,
            Clock clock, PassListener listener) {
        this.packs = Objects.requireNonNull(packs, "packs");
        this.screen = Objects.requireNonNull(screen, "screen");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.limits = Objects.requireNonNull(limits, "limits");
        this.requests = Objects.requireNonNull(requests, "requests");
        this.models = Objects.requireNonNull(models, "models");
        this.memory = Objects.requireNonNull(memory, "memory");
        this.tools = Objects.requireNonNull(tools, "tools");
        this.json = Objects.requireNonNull(json, "json");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.listener = Objects.requireNonNull(listener, "listener");
    }

    /**
     * Screens the requirements, then each answer and each decision note, oldest first, until the
     * screen refuses one. An answer a context brought in counts as a person's: a person gave it to an
     * earlier run, whose screen may have been weaker.
     */
    Stage screen(Stage.Screening stage, OperationContext context) {
        Optional<Stage> stopped = this.limits.stopped(context);
        if (stopped.isPresent()) {
            return stopped.get();
        }
        long began = this.clock.millis();
        Optional<ReasonCode> blocked = Optional.empty();
        for (String text : texts(context)) {
            blocked = this.screen.inspect(text, () -> context.ai().decisions().byRole(InputScreen.ROLE));
            if (blocked.isPresent()) {
                break;
            }
        }
        this.listener.screened(blocked.map(ReasonCode::code).orElse(InputScreen.ALLOWED),
                Duration.ofMillis(Math.max(0, this.clock.millis() - began)));
        if (blocked.isPresent()) {
            this.listener.guardrailViolated(PassListener.RUN, blocked.get());
            return new Stage.Escalated(blocked.get().code());
        }
        return stage.then() != null ? stage.then() : new Stage.Judging(stage.round());
    }

    /** One readiness round: the verdict sends the run to design, to the people asked, or to an end. */
    Stage judge(Stage.Judging stage, OperationContext context) {
        StepKey step = StepKey.of(AgentId.READINESS, stage.round());
        Map<String, Object> model = new LinkedHashMap<>();
        model.put("requirements", requirements(context));
        model.put("answers", answers(context));
        model.put("note", note(context, step));
        return attempt(context, stage, AgentId.READINESS, step, ReadinessVerdict.class, model, this.readiness::verify,
                verdict -> afterVerdict(context, stage, step, verdict));
    }

    /** One design step, on what the steps before it wrote. */
    Stage design(Stage.Designing stage, OperationContext context) {
        AgentId agent = new AgentId(stage.agent());
        StepKey step = StepKey.of(agent, 1);
        Map<String, Object> model = new LinkedHashMap<>();
        model.put("requirements", requirements(context));
        model.put("answers", answers(context));
        model.put("note", note(context, step));
        model.put("components", components(context));
        int next = DESIGN.indexOf(agent) + 1;
        Function<Object, Stage> then = output -> next < DESIGN.size() ? new Stage.Designing(DESIGN.get(next))
                : new Stage.Done();
        return switch (DESIGN.indexOf(agent)) {
            case 0 -> attempt(context, stage, agent, step, ComponentDraft.class, model, UnaryOperator.identity(),
                    then::apply);
            case 1 -> attempt(context, stage, agent, step, RiskList.class, model, UnaryOperator.identity(),
                    then::apply);
            case 2 -> attempt(context, stage, agent, step, TaskPlan.class, model, UnaryOperator.identity(),
                    then::apply);
            case 3 -> attempt(context, stage, agent, step, TraceabilityReport.class, model, UnaryOperator.identity(),
                    then::apply);
            case 4 -> technical(context, stage, agent, step, model, then);
            default -> throw new IllegalStateException(agent + " is not a design step");
        };
    }

    /**
     * The technical design. The application is surveyed in code first. A missing locator, a private
     * URL or an unrecognized tree asks a person and does not call the model. Survey text the input
     * screen refuses escalates the run.
     */
    private Stage technical(OperationContext context, Stage.Designing stage, AgentId agent, StepKey step,
            Map<String, Object> model, Function<Object, Stage> then) {
        ApplicationSources.SurveyResult outcome = this.applications.survey(locator(context, step));
        if (outcome instanceof ApplicationSources.SurveyResult.Blocked blocked) {
            return ask(context, stage, agent, step, blocked.reason());
        }
        ApplicationSources.SurveyResult.Ready ready = (ApplicationSources.SurveyResult.Ready) outcome;
        ApplicationSurvey survey = ready.survey();
        long began = this.clock.millis();
        Optional<ReasonCode> refused = this.screen.inspect(survey.text(),
                () -> context.ai().decisions().byRole(InputScreen.ROLE));
        this.listener.screened(refused.map(ReasonCode::code).orElse(InputScreen.ALLOWED),
                Duration.ofMillis(Math.max(0, this.clock.millis() - began)));
        if (refused.isPresent()) {
            this.listener.guardrailViolated(PassListener.RUN, refused.get());
            return new Stage.Escalated(refused.get().code());
        }
        context.addObject(survey);
        model.put("surveyName", survey.name());
        model.put("surveyLanguage", survey.language());
        model.put("surveyBuild", survey.build());
        model.put("surveyPresent", survey.present());
        model.put("surveySettled", String.join(", ", survey.dependencies()));
        model.put("surveyEntries", String.join(", ", survey.entryPoints()));
        model.put("tasks", tasks(context));
        model.put("trace", trace(context));
        return attempt(context, stage, agent, step, TechnicalDesign.class, model, UnaryOperator.identity(),
                design -> publish(context, ready.root(), design, then));
    }

    /**
     * Puts the design document on the board and into the application's {@code design} directory when
     * a change adds behavior the survey does not already contain. An update of behavior the survey
     * already contains stays on the board and is not written out.
     */
    private static Stage publish(OperationContext context, Path root, TechnicalDesign design,
            Function<Object, Stage> then) {
        Optional<TechnicalDesignDocument> document = TechnicalDesignDocument.of(design);
        if (document.isEmpty()) {
            return then.apply(design);
        }
        try {
            DesignDocuments.write(root, document.get().text());
        }
        catch (IOException ex) {
            return new Stage.Failed("technical-design-document");
        }
        context.addObject(document.get());
        return then.apply(design);
    }

    /** Asks a person why the application could not be surveyed, or escalates when the pack has no failed rule. */
    private Stage ask(OperationContext context, Stage.Designing stage, AgentId agent, StepKey step, String reason) {
        return this.requests.rules(agent).failed()
                .map(rule -> this.requests.open(context, agent, step, rule, reason, 0, "", 0, stage.again(),
                        stage.again()))
                .orElseGet(() -> new Stage.Escalated(reason));
    }

    /** The locator a person just supplied, or else the one the run started with. */
    private static String locator(OperationContext context, StepKey step) {
        String supplied = note(context, step);
        if (!supplied.isBlank()) {
            return supplied;
        }
        RunStart start = context.last(RunStart.class);
        return start == null ? "" : start.application();
    }

    private Stage afterVerdict(OperationContext context, Stage.Judging stage, StepKey step, ReadinessVerdict verdict) {
        if (verdict.status() == null) {
            return new Stage.Escalated(UNKNOWN_VERDICT);
        }
        return switch (verdict.status()) {
            case READY -> new Stage.Designing(DESIGN.getFirst());
            case NEEDS_CLARIFICATION -> stage.round() < this.settings.maxClarificationRounds()
                    ? new Stage.AwaitingAnswers(stage.round(), verdict.missing())
                    : roundsExhausted(context, stage, step);
        };
    }

    /** Readiness ran out of rounds: its pack's {@code failed} rule asks a person, or the run escalates. */
    private Stage roundsExhausted(OperationContext context, Stage.Judging stage, StepKey step) {
        return this.requests.rules(AgentId.READINESS).failed()
                .map(rule -> this.requests.open(context, AgentId.READINESS, step, rule, CLARIFICATION_ROUNDS, 0, "", 0,
                        stage.again(), stage.again()))
                .orElseGet(() -> new Stage.Escalated(CLARIFICATION_ROUNDS));
    }

    private <T> Stage attempt(OperationContext context, Stage current, AgentId agent, StepKey step, Class<T> type,
            Map<String, Object> model, UnaryOperator<T> check, Function<T, Stage> next) {
        Optional<Stage> stopped = this.limits.stopped(context);
        if (stopped.isPresent()) {
            return stopped.get();
        }
        AgentPack pack = this.packs.pack(agent);
        int number = attempts(context, step) + 1;
        int calls = context.getAgentProcess().getLlmInvocations().size();
        Optional<String> chosen = this.models.available(pack);
        T output;
        StepTools.Equipped equipped;
        try {
            PromptRunner runner = pack.withSystemPrompt(this.models.prompt(context, pack),
                    context.agentPlatform().getPlatformServices().getTemplateRenderer(), model);
            equipped = this.tools.equip(this.memory.remember(runner, pack, context), pack, context);
            output = equipped.runner().rendering(pack.template()).createObject(type, model);
        }
        catch (RuntimeException ex) {
            if (controlsFlow(ex)) {
                throw ex;
            }
            StepFailure failure = StepFailures.classify(ex);
            return failed(context, current, agent, step, number, failure, modelUsed(context, calls, chosen), ex,
                    movedOn(failure, pack, chosen));
        }
        if (output == null) {
            return failed(context, current, agent, step, number,
                    new StepFailure.Semantic(ReasonCode.EMPTY_OUTPUT, "the model returned nothing"),
                    modelUsed(context, calls, chosen), null, false);
        }
        Optional<StepFailure> shortfall = equipped.shortfall().get();
        if (shortfall.isPresent()) {
            return failed(context, current, agent, step, number, shortfall.get(), modelUsed(context, calls, chosen),
                    null, false);
        }
        T checked = check.apply(output);
        String written = this.json.writeValueAsString(checked);
        context.addObject(StepAttempt.succeeded(step, agent, number, type.getName(), written,
                modelUsed(context, calls, chosen)));
        context.addObject(checked);
        this.listener.attempted(agent, "succeeded", "");
        Stage then = next.apply(checked);
        return review(context, agent, step, number, written, current, then).orElse(then);
    }

    /**
     * Whether a fatal failure, such as a refused key or a missing model, put the model the try went to
     * aside so that its role now has another one to try.
     */
    private boolean movedOn(StepFailure failure, AgentPack pack, Optional<String> chosen) {
        return failure instanceof StepFailure.Fatal && chosen.isPresent()
                && this.models.available(pack).filter(next -> !next.equals(chosen.get())).isPresent();
    }

    /** {@code movedOn} retries a fatal failure, because the retry goes to another model. */
    private Stage failed(OperationContext context, Stage current, AgentId agent, StepKey step, int number,
            StepFailure failure, String model, RuntimeException cause, boolean movedOn) {
        context.addObject(StepAttempt.failed(step, agent, number, failure, model));
        this.listener.attempted(agent, failure.kind(), failure.reason());
        GUARDRAILS.stream().filter(failure::is).findFirst()
                .ifPresent(rule -> this.listener.guardrailViolated(agent.value(), rule));
        HumanRules rules = this.requests.rules(agent);
        List<StepFailure> inARow = failuresInARow(context, step);
        for (TryLimit limit : rules.tryLimits()) {
            if (limit.counts(failure) && limit.reached(inARow)) {
                return this.requests.open(context, agent, step, rules.rule(limit.rule()), failure.reason(),
                        inARow.size(), "", 0, current.again(), current.again());
            }
        }
        if (failure instanceof StepFailure.Fatal && !movedOn) {
            return rules.failed()
                    .map(rule -> this.requests.open(context, agent, step, rule, failure.reason(), inARow.size(), "", 0,
                            current.again(), current.again()))
                    .orElseGet(() -> new Stage.Failed(failure.reason()));
        }
        if (inARow.size() >= this.settings.maxTries()) {
            return rules.failed()
                    .map(rule -> this.requests.open(context, agent, step, rule, CONSECUTIVE_FAILURES, inARow.size(), "",
                            0, current.again(), current.again()))
                    .orElseGet(() -> new Stage.Escalated(CONSECUTIVE_FAILURES));
        }
        throw new ActionException.Transient("%s try %d failed: %s".formatted(step, number, failure.reason()), cause);
    }

    /** The first review rule the successful try's output meets holds the run for a person. */
    private Optional<Stage> review(OperationContext context, AgentId agent, StepKey step, int number, String output,
            Stage current, Stage then) {
        for (AskRule rule : this.requests.rules(agent).review()) {
            if (holds(rule, output)) {
                return Optional.of(this.requests.open(context, agent, step, rule, "", 0, output, number,
                        current.again(), then));
            }
        }
        return Optional.empty();
    }

    private static boolean holds(AskRule rule, String output) {
        return switch (rule.when()) {
            case AskCondition.Always always -> true;
            case AskCondition.Output matching -> matching.check().matches(output);
            case AskCondition.Failed failed -> false;
            case AskCondition.Tries tries -> false;
        };
    }

    /** The failures of {@code step} since its last success or a person's decision on it, oldest first. */
    static List<StepFailure> failuresInARow(OperationContext context, StepKey step) {
        List<StepFailure> failures = new ArrayList<>();
        for (Object entry : context.getObjects()) {
            switch (entry) {
                case StepAttempt attempt when attempt.step().equals(step.value()) -> {
                    if (attempt.succeeded()) {
                        failures.clear();
                    }
                    else {
                        failures.add(attempt.failure());
                    }
                }
                case HumanDecision decision when decision.step().equals(step.value()) -> failures.clear();
                default -> {
                }
            }
        }
        return failures;
    }

    private static int attempts(OperationContext context, StepKey step) {
        return (int) context.objectsOfType(StepAttempt.class).stream()
                .filter(attempt -> attempt.step().equals(step.value()))
                .count();
    }

    /** The note of the person who last sent {@code step} back with {@code needs-info}; empty otherwise. */
    private static String note(OperationContext context, StepKey step) {
        HumanDecision newest = null;
        for (HumanDecision decision : context.objectsOfType(HumanDecision.class)) {
            if (decision.step().equals(step.value())) {
                newest = decision;
            }
        }
        return newest != null && HumanOutcome.NEEDS_INFO.code().equals(newest.outcome()) ? newest.note() : "";
    }

    /** What the screen reads on {@code board}: the requirements, every answer and every decision note. */
    static List<String> texts(Blackboard board) {
        List<String> texts = new ArrayList<>();
        texts.add(requirements(board));
        board.objectsOfType(PriorAnswer.class).forEach(answer -> texts.add(answer.text()));
        board.objectsOfType(HumanDecision.class).stream().map(HumanDecision::note).filter(note -> !note.isBlank())
                .forEach(texts::add);
        return texts;
    }

    private static String requirements(Blackboard board) {
        RequirementsDocument document = board.last(RequirementsDocument.class);
        return document == null ? "" : document.text();
    }

    private static List<String> answers(OperationContext context) {
        return context.objectsOfType(PriorAnswer.class).stream().map(PriorAnswer::text).toList();
    }

    /** The newest task plan, one line per task. */
    private static List<Map<String, String>> tasks(OperationContext context) {
        TaskPlan plan = context.last(TaskPlan.class);
        if (plan == null) {
            return List.of();
        }
        return plan.tasks().stream()
                .map(task -> Map.of("id", task.id(), "requirementId", task.requirementId(), "summary", task.summary()))
                .toList();
    }

    /** The requirement ids the newest traceability report covers. */
    private static String trace(OperationContext context) {
        TraceabilityReport report = context.last(TraceabilityReport.class);
        return report == null ? "" : String.join(", ", report.coveredRequirementIds());
    }

    /** The newest component draft, one line per component, for the steps that read it. */
    private static List<Map<String, String>> components(OperationContext context) {
        ComponentDraft draft = context.last(ComponentDraft.class);
        if (draft == null) {
            return List.of();
        }
        return draft.components().stream()
                .map(component -> Map.of("id", component.id(), "name", component.name(), "cites",
                        String.join(", ", component.requirementIds())))
                .toList();
    }

    /** The model of the try's last call, or else the one its role chose: Embabel records only the calls that answered. */
    private static String modelUsed(OperationContext context, int callsBefore, Optional<String> chosen) {
        List<LlmInvocation> calls = context.getAgentProcess().getLlmInvocations();
        return calls.size() > callsBefore ? calls.getLast().getLlmMetadata().getName() : chosen.orElse("");
    }

    /** A signal for Embabel, such as a wait for a person, and not a {@link StepFailedException}, which fails the try. */
    private static boolean controlsFlow(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current instanceof StepFailedException) {
                return false;
            }
            if (current instanceof ToolControlFlowSignal) {
                return true;
            }
        }
        return false;
    }
}
