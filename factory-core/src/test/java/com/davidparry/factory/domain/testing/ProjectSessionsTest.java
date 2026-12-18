package com.davidparry.factory.domain.testing;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.BoardView;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectSessionsTest {

    @Test
    void withoutCheckoutsNothingIsInspectedOrWrittenAndARunIsUnverified() {
        ProjectSessions none = new ProjectSessions() {
        };
        BoardView board = new TestingFixtures().board();
        ProjectFacts.Target target = TestingFixtures.shop().testable().getFirst();

        none.rememberFacts(board, TestingFixtures.shop());
        none.beginTests(board, StepKey.of(AgentId.TESTS_UNIT, 1));
        none.writeScenarios(board, new ScenarioDraft(List.of()));
        none.writeTests(board, new RedTests(List.of(), List.of(), null));
        none.takeBack(board, StepKey.of(AgentId.TESTS_UNIT, 1));
        none.endTests(board);
        none.recordReview(board, List.of("Round 1: belongs-on-existing-type in the stub com.shop.Adoptions"));

        assertThat(none.inspect(board)).isEqualTo(ProjectFacts.none());
        assertThat(none.written(board)).isEmpty();
        assertThat(none.applySetup(board, TestSetupPlan.none())).isEmpty();
        assertThat(none.undefinedSteps(board, new ScenarioDraft(List.of()))).isEmpty();
        assertThat(none.runTests(board, target, TestRun.RED)).isEqualTo(TestRun.unverified(TestingFixtures.REPOSITORY,
                ".", TestRun.RED, List.of("no spec server runs tests")));
        assertThat(none.outline(board, target, List.of("com.shop"), List.of())).isEmpty();
        assertThat(none.typeExists(board, target, "com.shop.Cart")).isFalse();
    }
}
