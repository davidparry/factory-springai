package com.davidparry.factory.adapter.pass;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.domain.run.RunStatus;

import static org.assertj.core.api.Assertions.assertThat;

/** The stages as values: each one the run comes back to is new to the blackboard, and each end gives its outcome. */
class StageTest {

    @Test
    void aStageTheRunComesBackToIsANewValueWithTheSameContent() {
        List<Stage> stages = List.of(new Stage.Screening(1, new Stage.Designing("design.risks", null)),
                new Stage.Judging(2), new Stage.AwaitingAnswers(1, List.of("Which carrier?")),
                new Stage.Designing("design.components", null), new Stage.Done(), new Stage.Escalated("rounds"),
                new Stage.Failed("rejected-by-person"), new Stage.Stopped("kill-switch"));

        for (Stage stage : stages) {
            Stage again = stage.again();
            assertThat(again).as("%s again", stage).isNotEqualTo(stage).hasSameClassAs(stage);
            assertThat(again).usingRecursiveComparison().ignoringFields("visit", "then.visit").isEqualTo(stage);
        }
    }

    @Test
    void aWaitForAPersonRenewsWhereEachDecisionSendsTheRun() {
        Stage.Designing rerun = new Stage.Designing("design.components", null);
        Stage.Designing approved = new Stage.Designing("design.risks", null);
        Stage.AwaitingPerson waiting = new Stage.AwaitingPerson("HR-1", rerun, approved);

        Stage again = waiting.again();

        assertThat(again).isInstanceOfSatisfying(Stage.AwaitingPerson.class, renewed -> {
            assertThat(renewed.request()).isEqualTo("HR-1");
            assertThat(renewed.visit()).isNotEqualTo(waiting.visit());
            assertThat(renewed.rerun()).isNotEqualTo(rerun).extracting(Stage.Designing.class::cast)
                    .extracting(Stage.Designing::agent).isEqualTo("design.components");
            assertThat(renewed.approved()).isNotEqualTo(approved).extracting(Stage.Designing.class::cast)
                    .extracting(Stage.Designing::agent).isEqualTo("design.risks");
        });
    }

    @Test
    void aBlankVisitIsReplacedAndAStoredOneKept() {
        assertThat(new Stage.Judging(1, " ").visit()).isNotBlank();
        assertThat(new Stage.Judging(1, "visit-7").visit()).isEqualTo("visit-7");
        assertThat(new Stage.AwaitingAnswers(1, null).questions()).isEmpty();
    }

    @Test
    void eachEndGivesItsOutcome() {
        assertThat(new Stage.Done().complete()).isEqualTo(new Outcome(RunStatus.COMPLETED, ""));
        assertThat(new Stage.Escalated("rounds").escalate()).isEqualTo(new Outcome(RunStatus.ESCALATED, "rounds"));
        assertThat(new Stage.Failed("rejected-by-person").fail())
                .isEqualTo(new Outcome(RunStatus.FAILED, "rejected-by-person"));
        assertThat(new Stage.Stopped("run-deadline").stop()).isEqualTo(new Outcome(RunStatus.TERMINATED, "run-deadline"));
    }
}
