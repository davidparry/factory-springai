package com.davidparry.factory.adapter.graph;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.AttemptReport;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.RunBudget;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.readiness.SessionRepositories;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.testing.ArchitectureReview;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedCheck;
import com.davidparry.factory.domain.testing.RedFailureReview;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ReviewBrief;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;
import com.davidparry.factory.domain.testing.TestSetupPlan;
import com.davidparry.factory.domain.testing.TestingBrief;

/**
 * An attempt at one of the testing steps after the technical design. The agents only read; the
 * factory makes every write and every test run through the checkouts' spec servers, and what an
 * attempt wrote is taken back when the factory fails it, with the success the agent had recorded.
 *
 * <ul>
 * <li>{@code tests.setup} inspects every checkout, records the facts and remembers them, and runs each
 * testable unit's tests once before anything changes. With no gap, it succeeds without the model.
 * Otherwise the model chooses recipes, which the factory applies; inspected again, every unit that
 * had a gap has to have none ({@code setup-incomplete}), and its build has to compile with no test
 * failing that did not fail before ({@code setup-broke-build}).</li>
 * <li>{@code tests.scenarios} writes the draft's feature files, and the spec server validates the
 * catalog.</li>
 * <li>{@code tests.unit} writes the stubs and the tests, has every step of the scenarios matched by a
 * step definition and runs each unit's tests. {@link RedCheck} checks the observed run, and the
 * decision model reviews whether the failures are due to missing new behavior. A confirmed RED run,
 * or one this host cannot make, is carried in the output; any other is {@code tests-not-red}.</li>
 * <li>{@code architecture.review} reads what the round wrote against an outline of the code it
 * touches, which the factory fetches, checks it keeps what the design review found, and writes
 * nothing.</li>
 * </ul>
 *
 * <p>A round the review sent back first takes back what the rounds it replaces wrote, newest first,
 * and its step is told what the review found in what that step writes.
 *
 * <p>When this run wrote no requirement in a checkout the factory tests, the scenario and unit steps
 * succeed without the model, since there is nothing for them to cover. The facts and the runs come
 * from the client's repository and go into later prompts, so the screen reads them first, as it reads
 * the last failure a retry is told about; an injection, a harmful request or a screen that cannot
 * judge fails the step, which the pass then escalates.
 */
final class TestingSteps {

    /** The testing steps and their review, which a pass hands to this class. */
    static final Set<AgentId> STEPS = Set.of(AgentId.TESTS_SETUP, AgentId.TESTS_SCENARIOS, AgentId.TESTS_UNIT,
            AgentId.ARCHITECTURE_REVIEW);

    /** How much of the end of a broken build's output a failure quotes. */
    static final int OUTPUT_TAIL = 600;

    /** Room for compiler diagnostics and the build tool's footer in the RED retry. */
    private static final int RED_OUTPUT_TAIL = 2000;

    /** How many failing tests a failure names; the rest are counted. */
    static final int NAMED = 10;

    /** The failures whose detail the next attempt is told; a guard's refusal reaches it as its retry note already. */
    private static final Set<ReasonCode> NOTED = EnumSet.of(ReasonCode.SPEC_REFUSED, ReasonCode.SETUP_INCOMPLETE,
            ReasonCode.SETUP_BROKE_BUILD, ReasonCode.TESTS_NOT_RED);

    private final GraphRunDriver.Wiring wiring;

    private final RunBoard board;

    private final List<ContextId> contexts;

    TestingSteps(GraphRunDriver.Wiring wiring, RunBoard board, List<ContextId> contexts) {
        this.wiring = Objects.requireNonNull(wiring, "wiring");
        this.board = Objects.requireNonNull(board, "board");
        this.contexts = List.copyOf(contexts);
    }

    /** One attempt at {@code step}, whose input is the brief the route gave it. */
    @Nullable
    Object attempt(FactoryRoute.Step<?, ?> step, AttemptContext attempt) {
        if (AgentId.ARCHITECTURE_REVIEW.equals(step.agent())) {
            return review(step.key(), (ReviewBrief) step.input(), attempt);
        }
        TestingBrief brief = (TestingBrief) step.input();
        if (AgentId.TESTS_SETUP.equals(step.agent())) {
            return setUp(step.key(), brief, attempt);
        }
        if (AgentId.TESTS_SCENARIOS.equals(step.agent())) {
            return scenarios(step.key(), brief, attempt);
        }
        return unit(step.key(), brief, attempt);
    }

    private @Nullable TestSetupPlan setUp(StepKey key, TestingBrief brief, AttemptContext attempt) {
        SessionRepositories repositories = this.wiring.repositories();
        BoardView view = this.board.view();
        ProjectFacts facts = inspected();
        for (ProjectFacts.Target target : facts.testable()) {
            if (TestRun.recorded(view).stream().noneMatch(run -> TestRun.BASELINE.equals(run.kind()) && same(run, target))) {
                this.board.recordTestRun(screened(repositories.runTests(view, target, TestRun.BASELINE)));
            }
        }
        if (facts.gaps().isEmpty()) {
            return succeeded(AgentId.TESTS_SETUP, attempt, TestSetupPlan.none());
        }
        repositories.beginTests(view, key);
        TestSetupPlan plan = this.wiring.catalog().require(AgentId.TESTS_SETUP, TestingBrief.class, TestSetupPlan.class)
                .run(brief.with(List.of(), facts, notes(key, AgentId.TESTS_SETUP)), session(attempt));
        if (plan == null) {
            return null;
        }
        try {
            List<String> applied = repositories.applySetup(view, plan);
            ProjectFacts after = repositories.inspect(view);
            screen(after.text(), "the project facts");
            List<String> open = open(facts, after);
            if (!open.isEmpty()) {
                throw failed(ReasonCode.SETUP_INCOMPLETE, after(applied) + String.join("; ", open));
            }
            List<TestRun> runs = new ArrayList<>();
            List<String> broken = new ArrayList<>();
            for (ProjectFacts.Target target : facts.gaps()) {
                TestRun run = screened(repositories.runTests(view, target, TestRun.SETUP));
                runs.add(run);
                broke(view, target, run).ifPresent(broken::add);
            }
            if (!broken.isEmpty()) {
                throw failed(ReasonCode.SETUP_BROKE_BUILD, after(applied) + String.join("; ", broken));
            }
            this.board.recordProject(after);
            repositories.rememberFacts(view, after);
            runs.forEach(this.board::recordTestRun);
        }
        catch (RuntimeException failure) {
            throw takenBack(attempt, failure);
        }
        return succeeded(AgentId.TESTS_SETUP, attempt, plan);
    }

    private @Nullable ScenarioDraft scenarios(StepKey key, TestingBrief brief, AttemptContext attempt) {
        SessionRepositories repositories = this.wiring.repositories();
        BoardView view = this.board.view();
        ProjectFacts facts = ProjectFacts.newest(view);
        List<SpecRequirement> written = tested(facts, repositories.written(view));
        if (written.isEmpty()) {
            return succeeded(AgentId.TESTS_SCENARIOS, attempt, new ScenarioDraft(List.of()));
        }
        replaceRounds(key, List.of(AgentId.TESTS_UNIT, AgentId.TESTS_SCENARIOS));
        repositories.beginTests(view, key);
        ScenarioDraft draft = this.wiring.catalog().require(AgentId.TESTS_SCENARIOS, TestingBrief.class,
                ScenarioDraft.class).run(brief.with(written, facts, notes(key, AgentId.TESTS_SCENARIOS)),
                        session(attempt));
        if (draft == null) {
            return null;
        }
        try {
            repositories.writeScenarios(view, draft);
        }
        catch (RuntimeException failure) {
            throw takenBack(attempt, failure);
        }
        return succeeded(AgentId.TESTS_SCENARIOS, attempt, draft);
    }

    private @Nullable RedTests unit(StepKey key, TestingBrief brief, AttemptContext attempt) {
        SessionRepositories repositories = this.wiring.repositories();
        BoardView view = this.board.view();
        ProjectFacts facts = ProjectFacts.newest(view);
        List<SpecRequirement> written = tested(facts, repositories.written(view));
        if (written.isEmpty()) {
            return succeeded(AgentId.TESTS_UNIT, attempt, new RedTests(List.of(), List.of(), null));
        }
        replaceRounds(key, List.of(AgentId.TESTS_UNIT));
        repositories.beginTests(view, key);
        RedTests tests = this.wiring.catalog().require(AgentId.TESTS_UNIT, TestingBrief.class, RedTests.class)
                .run(brief.with(written, facts, notes(key, AgentId.TESTS_UNIT)), session(attempt));
        if (tests == null) {
            return null;
        }
        ScenarioDraft draft = brief.scenarios();
        TestRun shown = null;
        List<TestRun> runs = new ArrayList<>();
        List<RedFailureReview> red = new ArrayList<>();
        String fingerprint;
        try {
            repositories.writeTests(view, tests);
            List<String> undefined = repositories.undefinedSteps(view, draft);
            if (!undefined.isEmpty()) {
                throw failed(ReasonCode.TESTS_NOT_RED, "no step definition matches these steps, so their scenarios "
                        + "would not run: " + String.join("; ", undefined));
            }
            fingerprint = repositories.deliveryFingerprint(view);
            List<String> problems = new ArrayList<>();
            for (ProjectFacts.Target target : targets(facts, tests, draft)) {
                TestRun run = screened(repositories.runTests(view, target, TestRun.RED));
                runs.add(run);
                TestRun baseline = TestRun.baseline(view, target.repository(), target.unit().id()).orElse(null);
                List<RedCheck.Expected> expected = RedCheck.expected(facts, target, tests, draft);
                RedCheck.Verdict verdict = RedCheck.judge(baseline, run, expected);
                if (verdict.status() == RedCheck.Status.NOT_RED) {
                    String diagnostics = buildBroke(run) ? buildOutput(run, RED_OUTPUT_TAIL) : "";
                    problems.add(name(target) + ": " + String.join("; ", verdict.problems()) + diagnostics);
                }
                else if (verdict.red()) {
                    if (baseline == null || !baseline.compiled() || TestRun.BROKEN.equals(baseline.status())
                            || TestRun.TIMEOUT.equals(baseline.status()) || !reportsFailures(baseline)
                            || !reportsFailures(run)) {
                        problems.add(name(target) + ": a completed baseline and complete failure reports are required "
                                + "to distinguish new tests from existing failures");
                    }
                    else {
                        List<RedTests.TestFile> files = tests.files().stream().filter(file -> facts
                                .target(file.repository(), file.unit()).filter(target::equals).isPresent()).toList();
                        red.add(new RedFailureReview(written, baseline, run, expected, files));
                    }
                }
                if (shown == null || !TestRun.UNVERIFIED.equals(shown.status())) {
                    shown = run;
                }
            }
            if (!problems.isEmpty()) {
                throw failed(ReasonCode.TESTS_NOT_RED, String.join("\n", problems));
            }
            if (!fingerprint.equals(repositories.deliveryFingerprint(view))) {
                throw failed(ReasonCode.TESTS_NOT_RED, "The test run modified the reviewed checkout inputs");
            }
            red.forEach(review -> judgeRed(review, attempt));
            runs.forEach(this.board::recordTestRun);
        }
        catch (RuntimeException failure) {
            throw takenBack(attempt, failure);
        }
        RedTests ran = tests.withRuns(shown, runs, fingerprint);
        this.board.replaceSuccess(attempt, AgentId.TESTS_UNIT, ran);
        return ran;
    }

    private static boolean reportsFailures(TestRun run) {
        return run.outcomes().stream().filter(TestRun.Outcome::failed).count() == (long) run.failures() + run.errors();
    }

    private void judgeRed(RedFailureReview review, AttemptContext attempt) {
        screen(review.render(), "the RED review evidence");
        RedFailureReview.Judgment result = redJudgment(review, attempt);
        String unit = review.run().repository() + " " + review.run().unit();
        List<String> existing = review.preExistingFailures();
        if (!existing.isEmpty()) {
            throw failed(ReasonCode.TESTS_NOT_RED, unit + ": pre-existing tests still fail: " + named(existing)
                    + ". Fix the baseline failures before retrying; do not rewrite them as new tests.");
        }
        if (result == null || result.explanation() == null || result.explanation().isBlank()) {
            throw failed(ReasonCode.TESTS_NOT_RED, unit + ": the RED judge did not provide an evidence-based decision");
        }
        String explanation = result.explanation();
        screen(explanation, "the RED judge's explanation");
        if (!result.allFailuresExpectedRed()) {
            throw failed(ReasonCode.TESTS_NOT_RED, unit + ": the RED judge rejected the failure: " + explanation);
        }
    }

    private RedFailureReview.@Nullable Judgment redJudgment(RedFailureReview review, AttemptContext attempt) {
        AttemptReport judge = new AttemptReport();
        AttemptReport parent = attempt.report();
        AttemptContext nested = new AttemptContext(attempt.step(), attempt.number(), null, null, null, judge);
        RunBudget remaining = RunBudget.of(this.wiring.limits().maxTokens())
                .spend(this.board.tokensSpent()).spend(parent.tokens());
        try {
            return this.wiring.catalog().require(AgentId.TESTS_RED_REVIEW, RedFailureReview.class,
                    RedFailureReview.Judgment.class)
                    .run(review, new AgentSession(this.board.work(), remaining, nested, this.contexts));
        }
        finally {
            // Keep the draft's model and memory routing, but account for both calls under tests.unit.
            parent.usage(parent.promptTokens() + judge.promptTokens(), parent.completionTokens() + judge.completionTokens(),
                    parent.modelCalls() + judge.modelCalls(), parent.repairs() + judge.repairs(),
                    parent.costMicros() + judge.costMicros());
        }
    }

    /**
     * Reviews the newest round's scenarios, tests, stubs and methods with an outline of the code they
     * touch, told what the design review rounds found and whether the design was changed for it.
     * Its findings quote the client's code and go into later prompts, so the screen reads them first.
     * On the last round, a review that still asks for changes is marked final for a person to decide.
     * One that approves records in the technical design what the design review rounds and its own
     * earlier rounds found.
     */
    private @Nullable ArchitectureReview review(StepKey key, ReviewBrief brief, AttemptContext attempt) {
        SessionRepositories repositories = this.wiring.repositories();
        BoardView view = this.board.view();
        ProjectFacts facts = ProjectFacts.newest(view);
        List<SpecRequirement> written = tested(facts, repositories.written(view));
        if (written.isEmpty()) {
            return succeeded(AgentId.ARCHITECTURE_REVIEW, attempt,
                    new ArchitectureReview(ArchitectureReview.APPROVED, List.of(), false));
        }
        List<FactoryRoute.DesignFinding> design = FactoryRoute.designFindings(this.board);
        List<String> told = new ArrayList<>(design.stream().map(FactoryRoute.DesignFinding::note).toList());
        told.addAll(notes(key, AgentId.ARCHITECTURE_REVIEW));
        if (!brief.tests().fingerprint().isBlank()
                && !brief.tests().fingerprint().equals(repositories.deliveryFingerprint(view))) {
            throw failed(ReasonCode.TESTS_NOT_RED, "The checkout no longer matches the observed RED");
        }
        ArchitectureReview review = this.wiring.catalog().require(AgentId.ARCHITECTURE_REVIEW, ReviewBrief.class,
                ArchitectureReview.class).run(brief.with(written, facts, outline(view, facts, brief.tests()), told),
                        session(attempt));
        if (review == null) {
            return null;
        }
        try {
            screen(review.findings().stream().map(ArchitectureReview.Finding::note).collect(Collectors.joining("\n")),
                    "the review's findings");
        }
        catch (RuntimeException failure) {
            this.board.takeBackSuccess(attempt);
            throw failure;
        }
        if (review.approved()) {
            List<String> resolved = new ArrayList<>(design.stream().map(FactoryRoute.DesignFinding::line).toList());
            for (int round = 1; round < key.round(); round++) {
                String named = "Test round " + round + ": ";
                this.board.succeeded(StepKey.of(AgentId.ARCHITECTURE_REVIEW, round))
                        .ifPresent(found -> this.board.output(found, ArchitectureReview.class).findings()
                                .forEach(finding -> resolved.add(named + finding.note())));
            }
            if (!resolved.isEmpty()) {
                repositories.recordReview(view, resolved);
            }
        }
        boolean last = !review.approved() && key.round() >= this.wiring.limits().maxReviewRounds();
        try {
            ArchitectureReview checked = review.reviewed(last, repositories.deliveryFingerprint(view));
            this.board.replaceSuccess(attempt, AgentId.ARCHITECTURE_REVIEW, checked);
            return checked;
        }
        catch (RuntimeException failure) {
            this.board.takeBackSuccess(attempt);
            throw failure;
        }
    }

    /**
     * The spec servers' outline of the code the stubs, methods and tests touch: for each unit they are
     * in, their packages and the types the methods go on. It comes from the client's repository, so the
     * screen reads it first.
     */
    private String outline(BoardView view, ProjectFacts facts, RedTests tests) {
        StringBuilder text = new StringBuilder();
        for (ProjectFacts.Target target : facts.testable()) {
            Set<String> packages = new LinkedHashSet<>();
            List<String> types = new ArrayList<>();
            for (RedTests.Stub stub : tests.stubs()) {
                if (in(facts, target, stub.repository(), stub.unit())) {
                    packages.add(pkg(stub.type()));
                }
            }
            for (RedTests.Members members : tests.members()) {
                if (in(facts, target, members.repository(), members.unit())) {
                    packages.add(pkg(members.type()));
                    types.add(members.type());
                }
            }
            for (RedTests.TestFile file : tests.files()) {
                if (in(facts, target, file.repository(), file.unit())) {
                    target.unit().layout().tests().stream().filter(root -> file.path().startsWith(root + "/"))
                            .forEach(root -> packages.add(directory(file.path().substring(root.length() + 1))));
                }
            }
            packages.remove("");
            if (!packages.isEmpty()) {
                text.append("--- ").append(name(target)).append('\n').append(this.wiring.repositories()
                        .outline(view, target, List.copyOf(packages), List.copyOf(types)).strip()).append('\n');
            }
        }
        screen(text.toString(), "the outline of the code the tests touch");
        return text.toString();
    }

    /** Whether what an output names in {@code repository} and {@code unit} is in {@code target}. */
    private static boolean in(ProjectFacts facts, ProjectFacts.Target target, String repository, String unit) {
        return facts.target(repository, unit).filter(found -> name(found).equals(name(target))).isPresent();
    }

    /** The package of the qualified name {@code type}; empty for one in no package. */
    private static String pkg(String type) {
        return type.substring(0, Math.max(0, type.lastIndexOf('.')));
    }

    /** The package a source at {@code path}, relative to its root, is in, as its directories name it. */
    private static String directory(String path) {
        return path.substring(0, Math.max(0, path.lastIndexOf('/'))).replace('/', '.');
    }

    /**
     * Before a round the review sent back, takes back what the rounds it replaces wrote, newest first:
     * the unit tests' earlier rounds, then for the scenarios their own. Taking back a round that wrote
     * nothing, or one taken back already, changes nothing, so a retry or a resumed pass does it again.
     */
    private void replaceRounds(StepKey key, List<AgentId> replaced) {
        for (AgentId step : replaced) {
            for (int round = key.round() - 1; round >= 1; round--) {
                this.wiring.repositories().takeBack(this.board.view(), StepKey.of(step, round));
            }
        }
    }

    /**
     * The facts of every checkout, read by its spec server and by the screen, recorded on the board
     * unless they read as the newest already, and remembered for later runs. With no checkout, nothing
     * came from a repository, so the screen has nothing to read.
     */
    private ProjectFacts inspected() {
        SessionRepositories repositories = this.wiring.repositories();
        BoardView view = this.board.view();
        ProjectFacts facts = repositories.inspect(view);
        if (!facts.checkouts().isEmpty()) {
            screen(facts.text(), "the project facts");
        }
        if (!facts.equals(ProjectFacts.newest(view))) {
            this.board.recordProject(facts);
        }
        repositories.rememberFacts(view, facts);
        return facts;
    }

    /** Every unit that had a gap, found again without one. */
    private static List<String> open(ProjectFacts before, ProjectFacts after) {
        List<String> open = new ArrayList<>();
        for (ProjectFacts.Target gap : before.gaps()) {
            Optional<ProjectFacts.Target> now = after.target(gap.repository(), gap.unit().id())
                    .filter(found -> found.unit().testable());
            if (now.isEmpty()) {
                open.add(name(gap) + " is no longer a unit the factory tests");
            }
            else if (!now.get().unit().gaps().isEmpty()) {
                open.add(name(gap) + " still has " + String.join(", ", now.get().unit().gaps()));
            }
        }
        return open;
    }

    /**
     * Why the run after setup broke the unit's build: it compiled before and does not now, or a test
     * fails that did not before. A run this host could not make, or a build that did not compile
     * before setup either, has nothing to compare.
     */
    private static Optional<String> broke(BoardView view, ProjectFacts.Target target, TestRun run) {
        Optional<TestRun> before = TestRun.baseline(view, target.repository(), target.unit().id());
        if (TestRun.UNVERIFIED.equals(run.status()) || before.filter(baseline -> !baseline.compiled()).isPresent()) {
            return Optional.empty();
        }
        if (buildBroke(run)) {
            return Optional.of(name(target) + ": " + run.summary() + buildOutput(run, OUTPUT_TAIL));
        }
        List<String> failing = run.newFailures(before.orElse(null)).stream().map(TestRun.Outcome::test).toList();
        if (failing.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(name(target) + ": " + named(failing) + " fail now and did not before setup");
    }

    private static boolean buildBroke(TestRun run) {
        return !run.compiled() || TestRun.BROKEN.equals(run.status()) || TestRun.TIMEOUT.equals(run.status());
    }

    private static String buildOutput(TestRun run, int limit) {
        String output = run.output().strip();
        return output.isEmpty() ? "" : "; the build ended with: "
                + output.substring(Math.max(0, output.length() - limit));
    }

    /** The units the test files and the scenarios are in, in the order the facts list them. */
    private static List<ProjectFacts.Target> targets(ProjectFacts facts, RedTests tests, ScenarioDraft draft) {
        Set<String> named = new HashSet<>();
        tests.files().forEach(file -> facts.target(file.repository(), file.unit()).ifPresent(found -> named.add(name(found))));
        draft.features().forEach(feature -> facts.target(feature.repository(), feature.unit())
                .ifPresent(found -> named.add(name(found))));
        return facts.testable().stream().filter(target -> named.contains(name(target))).toList();
    }

    /** The requirements written in a checkout with a unit the factory tests, which the steps cover. */
    private static List<SpecRequirement> tested(ProjectFacts facts, List<SpecRequirement> written) {
        Set<String> repositories = facts.testable().stream().map(ProjectFacts.Target::repository)
                .collect(Collectors.toSet());
        return written.stream().filter(requirement -> repositories.contains(requirement.repository())).toList();
    }

    /**
     * What the review that sent the step's round back found in what {@code agent} writes, then what the
     * last failed attempt at the step leaves the next one to know, once the screen has read it.
     */
    private List<String> notes(StepKey key, AgentId agent) {
        List<String> notes = new ArrayList<>(sentBack(key, agent));
        StepFailure last = this.board.history(key).lastFailure();
        if (last instanceof StepFailure.Semantic semantic && NOTED.stream().anyMatch(semantic::is)) {
            screen(semantic.detail(), "the last attempt's failure");
            notes.add("The last attempt failed with " + semantic.reason() + ": " + semantic.detail());
        }
        return List.copyOf(notes);
    }

    /**
     * The findings of the review of the round before {@code key}'s: those about the scenarios for the
     * scenario step, those about the stubs, methods and tests for the unit step, and all of them for
     * the review, which checks they were taken up. The screen read them when the review ran.
     */
    private List<String> sentBack(StepKey key, AgentId agent) {
        int round = key.round() - 1;
        if (round < 1) {
            return List.of();
        }
        boolean all = AgentId.ARCHITECTURE_REVIEW.equals(agent);
        boolean scenarios = AgentId.TESTS_SCENARIOS.equals(agent);
        List<String> findings = this.board.succeeded(StepKey.of(AgentId.ARCHITECTURE_REVIEW, round))
                .map(found -> this.board.output(found, ArchitectureReview.class).findings().stream()
                        .filter(finding -> all || ArchitectureReview.SCENARIO.equals(finding.target()) == scenarios)
                        .map(finding -> "The review of round " + round + " found " + finding.note())
                        .toList())
                .orElse(List.of());
        List<String> notes = new ArrayList<>(findings);
        DeliveryRoute.testFeedback(this.board, round).ifPresent(blocker -> notes.add(
                "Development sent back " + blocker.repository() + " " + blocker.ref() + ": " + blocker.feedback()));
        return notes;
    }

    private TestRun screened(TestRun run) {
        StringBuilder text = new StringBuilder(run.summary()).append('\n').append(run.output());
        run.outcomes().forEach(outcome -> text.append('\n').append(outcome.test()).append(": ").append(outcome.type())
                .append(' ').append(outcome.message()).append(' ').append(outcome.cause()));
        screen(text.toString(), "the test run of " + run.repository() + " " + run.unit());
        return run;
    }

    private void screen(String text, String what) {
        Optional<ReasonCode> refused = this.wiring.screen().inspect(text).filter(RunPass.SCREENED::contains);
        if (refused.isPresent()) {
            throw new StepFailureException(new StepFailure.Fatal(refused.get(), "the screen refused " + what));
        }
    }

    /** Takes back what the attempt wrote and the success the agent recorded for it; {@code failure} stands. */
    private RuntimeException takenBack(AttemptContext attempt, RuntimeException failure) {
        this.wiring.repositories().takeBack(this.board.view(), attempt.step());
        this.board.takeBackSuccess(attempt);
        return failure;
    }

    /** Records {@code value} as the attempt's success, unless the agent recorded one already. */
    private <T> T succeeded(AgentId agent, AttemptContext attempt, T value) {
        if (this.board.succeeded(attempt.step()).isEmpty()) {
            this.board.recordSuccess(attempt, agent, value);
        }
        return value;
    }

    private AgentSession session(AttemptContext attempt) {
        RunBudget budget = RunBudget.of(this.wiring.limits().maxTokens()).spend(this.board.tokensSpent());
        return new AgentSession(this.board.work(), budget, attempt, this.contexts);
    }

    private static StepFailureException failed(ReasonCode reason, String detail) {
        return new StepFailureException(new StepFailure.Semantic(reason, detail));
    }

    private static String after(List<String> applied) {
        return applied.isEmpty() ? "" : "after " + String.join("; ", applied) + ": ";
    }

    private static String named(List<String> tests) {
        List<String> first = tests.subList(0, Math.min(NAMED, tests.size()));
        return String.join(", ", first) + (tests.size() > first.size() ? " and " + (tests.size() - first.size())
                + " more" : "");
    }

    private static boolean same(TestRun run, ProjectFacts.Target target) {
        return run.repository().equals(target.repository()) && run.unit().equals(target.unit().id());
    }

    private static String name(ProjectFacts.Target target) {
        return target.repository() + " " + target.unit().id();
    }
}
