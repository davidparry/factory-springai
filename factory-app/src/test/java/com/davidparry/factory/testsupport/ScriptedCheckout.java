package com.davidparry.factory.testsupport;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.readiness.SessionRepositories;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.RedTests;
import com.davidparry.factory.domain.testing.ScenarioDraft;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;
import com.davidparry.factory.domain.testing.TestSetupPlan;

/**
 * The run's checkout as a scenario scripts it. Until a scenario scripts one there is none, as with
 * {@link NoCheckout}: no facts, no requirement written, and no test run made here. A scripted checkout
 * answers each inspection with the next facts it was given, the last again once they run out, holds
 * the requirements the run wrote, and answers a test run with the one scripted for its kind; what the
 * factory would write, take back or add to the technical design is noted instead. Nothing is checked
 * out, so the steps before the test branch run as they do without a checkout.
 */
public final class ScriptedCheckout implements SessionRepositories {

    private final List<ProjectFacts> inspections = new CopyOnWriteArrayList<>();

    private final Map<String, TestRun> runs = new ConcurrentHashMap<>();

    private final List<String> ran = new CopyOnWriteArrayList<>();

    private final List<TestSetupPlan> setups = new CopyOnWriteArrayList<>();

    private final List<ScenarioDraft> scenarios = new CopyOnWriteArrayList<>();

    private final List<RedTests> tests = new CopyOnWriteArrayList<>();

    private final List<StepKey> takenBack = new CopyOnWriteArrayList<>();

    private final List<List<String>> reviews = new CopyOnWriteArrayList<>();

    private volatile List<SpecRequirement> written = List.of();

    private int inspected;

    /** Back to no checkout, forgetting what was scripted and noted. */
    public synchronized void reset() {
        this.inspections.clear();
        this.runs.clear();
        this.ran.clear();
        this.setups.clear();
        this.scenarios.clear();
        this.tests.clear();
        this.takenBack.clear();
        this.reviews.clear();
        this.written = List.of();
        this.inspected = 0;
    }

    /** Answers the next inspections with {@code facts}, in order, and the last of them after that. */
    public synchronized ScriptedCheckout inspects(List<ProjectFacts> facts) {
        this.inspections.addAll(facts);
        return this;
    }

    /** Says the run wrote {@code requirements}. */
    public ScriptedCheckout wrote(List<SpecRequirement> requirements) {
        this.written = List.copyOf(requirements);
        return this;
    }

    /** Whether the run wrote a requirement, so the design review asks its model. */
    public boolean wroteRequirements() {
        return !this.written.isEmpty();
    }

    /** Answers every test run of {@code run}'s kind with {@code run}. */
    public ScriptedCheckout runs(TestRun run) {
        this.runs.put(run.kind(), run);
        return this;
    }

    /** The kind of each test run asked for, oldest first. */
    public List<String> ran() {
        return List.copyOf(this.ran);
    }

    /** Each setup plan the factory applied, oldest first. */
    public List<TestSetupPlan> setups() {
        return List.copyOf(this.setups);
    }

    /** Each scenario draft the factory wrote, oldest first. */
    public List<ScenarioDraft> scenarios() {
        return List.copyOf(this.scenarios);
    }

    /** Each set of tests and stubs the factory wrote, oldest first. */
    public List<RedTests> tests() {
        return List.copyOf(this.tests);
    }

    /** Each step round the factory took back before the review's rerun, oldest first. */
    public List<StepKey> takenBack() {
        return List.copyOf(this.takenBack);
    }

    /** What each review that sent the run back resolved, as the technical design gained it, oldest first. */
    public List<List<String>> reviews() {
        return List.copyOf(this.reviews);
    }

    @Override
    public Optional<String> prepare(BoardView board) {
        return Optional.empty();
    }

    @Override
    public synchronized ProjectFacts inspect(BoardView board) {
        if (this.inspections.isEmpty()) {
            return ProjectFacts.none();
        }
        ProjectFacts facts = this.inspections.get(Math.min(this.inspected, this.inspections.size() - 1));
        this.inspected++;
        return facts;
    }

    @Override
    public List<SpecRequirement> written(BoardView board) {
        return this.written;
    }

    @Override
    public List<String> applySetup(BoardView board, TestSetupPlan plan) {
        this.setups.add(plan);
        return plan.choices().stream().map(choice -> choice.recipe() + " in " + choice.repository() + " "
                + choice.unit()).toList();
    }

    @Override
    public void writeScenarios(BoardView board, ScenarioDraft draft) {
        this.scenarios.add(draft);
    }

    @Override
    public void writeTests(BoardView board, RedTests written) {
        this.tests.add(written);
    }

    @Override
    public void takeBack(BoardView board, StepKey step) {
        this.takenBack.add(step);
    }

    @Override
    public void recordReview(BoardView board, List<String> resolved) {
        this.reviews.add(List.copyOf(resolved));
    }

    @Override
    public TestRun runTests(BoardView board, ProjectFacts.Target target, String kind) {
        this.ran.add(kind);
        TestRun run = this.runs.get(kind);
        return run == null ? SessionRepositories.super.runTests(board, target, kind) : run;
    }

    /** The checkout every scenario shares, in place of {@link NoCheckout}'s. */
    @TestConfiguration(proxyBeanMethods = false)
    public static class Beans {

        @Bean
        @Primary
        ScriptedCheckout scriptedCheckout() {
            return new ScriptedCheckout();
        }
    }
}
