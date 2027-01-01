package com.davidparry.factory.adapter.assurance;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import com.davidparry.factory.adapter.agent.OutputGate;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AgentSpec;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.AttemptReport;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.RunBudget;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.assurance.Assessed;
import com.davidparry.factory.domain.assurance.Assessment;
import com.davidparry.factory.domain.assurance.JudgeBrief;
import com.davidparry.factory.domain.assurance.Judged;
import com.davidparry.factory.domain.assurance.Rubric;
import com.davidparry.factory.domain.assurance.Severity;
import com.davidparry.factory.domain.assurance.Violation;
import com.davidparry.factory.domain.memory.BoardFence;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.NewEntry;
import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.domain.run.RunBoard;

/**
 * The gate every guarded output of an assured run passes. An agent whose rubric names the shared
 * judge has its output scored; a rejection asks the agent again with the remediation, at most
 * {@link #ROUNDS} times, and then fails the step. A judge that gives no assessment, or a run that
 * spent its judging budget, fails the step too. A reviewer's own scores are held to the threshold of
 * the agent it reviews. Judges are never judged.
 */
public final class JudgeGate implements OutputGate {

    /** The most remediation rounds. */
    public static final int ROUNDS = 2;

    /** Agents that judge others. */
    public static final Set<AgentId> JUDGES = Set.of(AgentId.QUALITY_JUDGE, AgentId.SECURITY_REVIEW,
            AgentId.ARCHITECTURE_SELECT, AgentId.ARCHITECTURE_DESIGN_REVIEW, AgentId.ARCHITECTURE_REVIEW,
            AgentId.ARCHITECTURE_DELIVERY_REVIEW, AgentId.TESTS_RED_REVIEW, AgentId.DEVELOPMENT_VALIDATE,
            AgentId.IMPROVEMENT_REVIEW);

    static final Set<ReasonCode> REFUSED = Set.of(ReasonCode.PROMPT_INJECTION, ReasonCode.HARMFUL_REQUEST,
            ReasonCode.SCREEN_UNAVAILABLE);

    private static final String JUDGE = AgentId.QUALITY_JUDGE.value();

    private final Map<AgentId, Rubric> rubrics;

    private final Supplier<Agent<JudgeBrief, Assessment>> judge;

    private final MemoryStore memory;

    private final MemoryCodec codec;

    private final PromptScreen screen;

    private final Lessons lessons;

    private final AssuranceListener listener;

    private final Settings settings;

    /**
     * @param rounds remediation rounds, at most {@link #ROUNDS}
     * @param budget tokens the shared judge may spend in one run
     */
    public record Settings(int rounds, long budget) {

        public Settings {
            rounds = Math.clamp(rounds, 0, ROUNDS);
        }
    }

    public JudgeGate(Map<AgentId, Rubric> rubrics, Supplier<Agent<JudgeBrief, Assessment>> judge, MemoryStore memory,
            MemoryCodec codec, PromptScreen screen, Lessons lessons, AssuranceListener listener, Settings settings) {
        rubrics.keySet().stream().filter(JUDGES::contains).findFirst().ifPresent(id -> {
            throw new IllegalStateException("'" + id + "' is a judge and cannot declare a judge of its own");
        });
        this.rubrics = Map.copyOf(rubrics);
        this.judge = judge;
        this.memory = BoardFence.writes(memory);
        this.codec = codec;
        this.screen = screen;
        this.lessons = lessons;
        this.listener = listener;
        this.settings = settings;
    }

    public Rubric rubric(AgentId agent) {
        return this.rubrics.getOrDefault(agent, Rubric.NONE);
    }

    @Override
    public <O> Passed<O> pass(AgentSpec<?, O> spec, String task, AgentSession session, O output,
            Function<String, O> again) {
        if (AgentId.MEMORY_SELECTOR.equals(spec.id())) {
            return new Passed<>(selected(spec, task, session, output), List.of());
        }
        AttemptContext attempt = session.attempt();
        if (attempt == null) {
            return new Passed<>(output, List.of());
        }
        RunBoard board = new RunBoard(this.memory, this.codec, session.workId());
        if (!AssuranceBoard.assured(board.view())) {
            return new Passed<>(output, List.of());
        }
        List<NewEntry> records = new ArrayList<>();
        attempt.report().toolCalls().stream().filter(JudgeGate::doubtful).limit(1).forEach(call -> {
            Violation violation = new Violation(Violation.TOOL_RESULT, Severity.LOW.code(), attempt.step().value(),
                    "A tool returned nothing or was withheld: " + call);
            records.add(AssuranceBoard.entry(this.codec, violation));
            this.listener.violated(violation);
            this.lessons.violated(board.work(), spec.id().value(), violation);
        });
        O kept = output;
        if (output instanceof Assessed<?> review && review.assessment() != null) {
            kept = spec.outputType().cast(scored(spec.id(), board, attempt, review, records));
        }
        else if (JUDGE.equals(rubric(spec.id()).by())) {
            kept = judged(spec, task, session, output, again, board, records);
        }
        if (spec.options().factoryRecords() && !records.isEmpty()) {
            board.appendAtHead(RunBoard.COORDINATOR, records);
        }
        return new Passed<>(kept, records);
    }

    /** A tool result that is empty, or that the screen withheld. */
    static boolean doubtful(String call) {
        String result = call.substring(call.indexOf(" -> ") + 4).strip();
        return result.isEmpty() || result.equals("null") || result.contains("the screen withheld");
    }

    private Object scored(AgentId reviewer, RunBoard board, AttemptContext attempt, Assessed<?> review,
            List<NewEntry> records) {
        Map.Entry<AgentId, Rubric> subject = this.rubrics.entrySet().stream()
                .filter(entry -> entry.getValue().by().equals(reviewer.value()))
                .max(Map.Entry.comparingByValue(java.util.Comparator.comparingInt(Rubric::threshold)))
                .orElse(Map.entry(reviewer, Rubric.NONE));
        Object held;
        try {
            held = review.heldTo(subject.getValue().threshold());
        }
        catch (IllegalArgumentException inconsistent) {
            throw new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID,
                    "the review approves but its scores are below " + subject.getValue().threshold()
                            + "; ask for changes with findings, or score again"));
        }
        Judged judged = Judged.of(attempt.step().value(), subject.getKey().value(), reviewer.value(),
                attempt.report().tokens(), ((Assessed<?>) held).assessment());
        heard(board, judged, attempt.step().round() > 1);
        records.add(AssuranceBoard.entry(this.codec, judged));
        return held;
    }

    private <O> O judged(AgentSpec<?, O> spec, String task, AgentSession session, O output,
            Function<String, O> again, RunBoard board, List<NewEntry> records) {
        AttemptContext attempt = session.attempt();
        String requirements = board.requirements().orElse("");
        String upstream = board.attempts().stream().filter(recorded -> recorded.attempt().succeeded())
                .toList().reversed().stream().limit(3)
                .map(recorded -> recorded.attempt().step() + ": " + recorded.attempt().output())
                .collect(Collectors.joining("\n"));
        long spent = board.view().all(AssuranceBoard.SLICE, Judged.class).stream()
                .filter(judged -> JUDGE.equals(judged.judge())).mapToLong(Judged::tokens).sum();
        O current = output;
        String earlier = Objects.requireNonNullElse(attempt.retryNote(), "");
        for (int round = 0;; round++) {
            if (spent >= this.settings.budget()) {
                throw refused(spec.id(), board, records, ReasonCode.JUDGE_BUDGET,
                        "the run spent the " + this.settings.budget() + " tokens judging may use");
            }
            AttemptReport cost = new AttemptReport();
            JudgeBrief brief = new JudgeBrief(spec.id().value(), rubric(spec.id()), requirements, task, upstream,
                    attempt.report().toolCalls(), earlier, this.codec.encode(current));
            Assessment assessment;
            try {
                assessment = assess(brief, new AgentSession(session.workId(),
                        session.budget().spend(attempt.report().tokens()),
                        new AttemptContext(attempt.step(), attempt.number(), null, null, null, cost),
                        session.contexts()));
            }
            catch (StepFailureException unavailable) {
                attempt.report().add(cost);
                throw refused(spec.id(), board, records, ReasonCode.JUDGE_UNAVAILABLE,
                        unavailable.failure().detail());
            }
            attempt.report().add(cost);
            spent += cost.tokens();
            Judged judged = Judged.of(attempt.step().value(), spec.id().value(), JUDGE, cost.tokens(), assessment);
            heard(board, judged, round > 0);
            records.add(AssuranceBoard.entry(this.codec, judged));
            if (assessment.accepted()) {
                return current;
            }
            if (round >= this.settings.rounds()) {
                throw refused(spec.id(), board, records, ReasonCode.JUDGE_REJECTED,
                        "the judge rejected the output: " + assessment.advice());
            }
            earlier = assessment.advice();
            current = again.apply(task + "\n\nAn independent judge rejected your previous answer. It " + earlier
                    + "\nAnswer again in full and fix this.");
        }
    }

    /** A memory choice is judged once; a refusal leaves the choice to the planner. */
    private <O> O selected(AgentSpec<?, O> spec, String task, AgentSession session, O output) {
        Rubric rubric = rubric(spec.id());
        if (!JUDGE.equals(rubric.by())) {
            return output;
        }
        AttemptReport cost = new AttemptReport();
        Assessment assessment = assess(new JudgeBrief(spec.id().value(), rubric, "", task, "", List.of(), "",
                this.codec.encode(output)), alone(session, spec.id(), cost));
        this.listener.judged(Judged.of(spec.id().value(), spec.id().value(), JUDGE, cost.tokens(), assessment));
        if (!assessment.accepted()) {
            throw new StepFailureException(new StepFailure.Fatal(ReasonCode.JUDGE_REJECTED, assessment.advice()));
        }
        return output;
    }

    /** Judges an output made outside a run's steps. */
    Judged outside(AgentId agent, AgentSession session, String task, String output) {
        AttemptReport cost = new AttemptReport();
        Assessment assessment = assess(new JudgeBrief(agent.value(), rubric(agent), "", task, "", List.of(), "",
                output), alone(session, agent, cost));
        Judged judged = Judged.of(agent.value(), agent.value(), JUDGE, cost.tokens(), assessment);
        this.listener.judged(judged);
        this.lessons.judged(session.workId(), judged, false);
        return judged;
    }

    static AgentSession alone(AgentSession session, AgentId agent, AttemptReport cost) {
        return new AgentSession(session.workId(), RunBudget.unlimited(), new AttemptContext(StepKey.of(agent, 1), 1,
                null, null, null, cost), session.contexts());
    }

    /** The judge's assessment held to the rubric. Any failure to get a usable one is {@code judge-unavailable}. */
    private Assessment assess(JudgeBrief brief, AgentSession session) {
        Assessment assessment;
        try {
            assessment = Objects.requireNonNull(this.judge.get().run(brief, session)).heldTo(brief.rubric().threshold());
        }
        catch (BoardFence.Lost lost) {
            throw lost;
        }
        catch (RuntimeException failed) {
            throw unavailable("the judge gave no assessment (" + failed.getClass().getSimpleName() + ")");
        }
        if (assessment.scores().isEmpty()) {
            throw unavailable("the judge scored no criterion");
        }
        if (this.screen.inspect(assessment.advice()).filter(REFUSED::contains).isPresent()) {
            throw unavailable("the screen refused the judge's advice");
        }
        return assessment;
    }

    private static StepFailureException unavailable(String detail) {
        return new StepFailureException(new StepFailure.Fatal(ReasonCode.JUDGE_UNAVAILABLE, detail));
    }

    private void heard(RunBoard board, Judged judged, boolean retried) {
        this.listener.judged(judged);
        this.lessons.judged(board.work(), judged, retried);
    }

    /** Keeps the judgments made so far, since the agent's own write will not happen. */
    private StepFailureException refused(AgentId agent, RunBoard board, List<NewEntry> records, ReasonCode reason,
            String detail) {
        if (!records.isEmpty()) {
            board.appendAtHead(RunBoard.COORDINATOR, records);
        }
        if (reason != ReasonCode.JUDGE_REJECTED) {
            this.listener.unjudged(agent.value(), reason.code());
        }
        return new StepFailureException(new StepFailure.Fatal(reason, detail));
    }
}
