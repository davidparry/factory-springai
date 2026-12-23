package com.davidparry.factory.domain.testing;

import java.util.List;

import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.BoardView;

/**
 * The run's checkouts as the testing steps work in them, each through its own spec server. The factory
 * makes every write and every test run here; the testing agents only read. Each write is noted under the
 * step and round that {@link #beginTests} began, in a journal kept beside the checkouts, so
 * {@link #takeBack} restores what that step and round wrote, even after a restart, until
 * {@link #endTests} drops the journals once the chain is done. A write the server refuses takes back what
 * the step wrote and fails it. On a run without checkouts there are no facts, no requirement was written,
 * nothing is written, and a test run is one this host did not make.
 */
public interface ProjectSessions {

    /**
     * How every checkout the run opened builds and tests, as its spec server inspects it now. A checkout
     * whose server did not start or refused has no units, and says why.
     */
    default ProjectFacts inspect(BoardView board) {
        return ProjectFacts.none();
    }

    /** Pins each checkout's facts in long-term memory, once the run has recorded them on {@code board}. */
    default void rememberFacts(BoardView board, ProjectFacts facts) {
    }

    /** The requirements this run wrote: each one derived from an ask the catalog step recorded, business or technical. */
    default List<SpecRequirement> written(BoardView board) {
        return List.of();
    }

    /**
     * Notes the writes that follow under {@code step}, after taking back what an earlier attempt of the
     * same step and round left, so a rerun starts from the checkout the step first found.
     */
    default void beginTests(BoardView board, StepKey step) {
    }

    /**
     * Takes back what {@code step} wrote: each changed file as it was, and each new file removed. Taking
     * back a step that wrote nothing, or one taken back already, changes nothing.
     */
    default void takeBack(BoardView board, StepKey step) {
    }

    /** Drops every journal the run's testing steps kept, leaving the checkouts as they wrote them. */
    default void endTests(BoardView board) {
    }

    /** Applies each choice's recipe to its unit; one line per choice, naming what it added and the files it wrote. */
    default List<String> applySetup(BoardView board, TestSetupPlan plan) {
        return List.of();
    }

    /** Writes each feature file of {@code draft} that is not there yet, then its scenarios, and validates the catalog. */
    default void writeScenarios(BoardView board, ScenarioDraft draft) {
    }

    /** Writes the stubs of {@code tests}, then the methods it adds to types that exist, then its test sources. */
    default void writeTests(BoardView board, RedTests tests) {
    }

    /** Each step of {@code draft}'s feature files that no step definition matches, or that could not be read. */
    default List<String> undefinedSteps(BoardView board, ScenarioDraft draft) {
        return List.of();
    }

    /** Runs the tests of {@code target}, recorded as a run of {@code kind}. */
    default TestRun runTests(BoardView board, ProjectFacts.Target target, String kind) {
        return TestRun.unverified(target.repository(), target.unit().id(), kind, List.of("no spec server runs tests"));
    }

    /** Fingerprints the working inputs, or returns blank when the checkout adapter cannot attest to them. */
    default String deliveryFingerprint(BoardView board) {
        return "";
    }

    /**
     * The conventions of {@code target}'s languages and frameworks and an outline of its code in
     * {@code packages} and of {@code types}, as its spec server reads them, or why it could not.
     */
    default String outline(BoardView board, ProjectFacts.Target target, List<String> packages, List<String> types) {
        return "";
    }

    /** Whether the source of the Java type {@code type} is in one of the production roots of {@code target}'s unit. */
    default boolean typeExists(BoardView board, ProjectFacts.Target target, String type) {
        return false;
    }

    /**
     * Ends each checkout's {@code design/technical-design.md} with an {@code ## Architecture review}
     * section listing {@code resolved}, the findings that sent the design or the tests back before a
     * review approved them, and those a person let stand, in place of the section an earlier call wrote.
     */
    default void recordReview(BoardView board, List<String> resolved) {
    }
}
