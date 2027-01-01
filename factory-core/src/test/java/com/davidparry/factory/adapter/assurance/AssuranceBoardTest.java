package com.davidparry.factory.adapter.assurance;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.assurance.Assessment;
import com.davidparry.factory.domain.assurance.Assured;
import com.davidparry.factory.domain.assurance.Judged;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.SecurityReview;
import com.davidparry.factory.domain.assurance.Selection;
import com.davidparry.factory.domain.assurance.Violation;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class AssuranceBoardTest {

    @Test
    void theSummaryReadsTheMarkTheJudgmentsAndTheOutputs() {
        RunBoard board = new RunBoard(new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec(),
                new WorkId("REQ-7"));
        AssuranceBoard.record(board, JsonFixtures.codec(), Assured.CURRENT);
        Judged judged = Judged.of("architecture.survey#1", "architecture.survey", "quality.judge", 12,
                new Assessment(List.of(new Assessment.Score("fits", 90, "seen")), 70, 0.9, List.of(), List.of()));
        AssuranceBoard.record(board, JsonFixtures.codec(), judged);
        Violation violation = new Violation(Violation.PRECONDITION, "high", "readiness", "survey missing");
        AssuranceBoard.record(board, JsonFixtures.codec(), violation);
        board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.SECURITY_REVIEW, 1)), AgentId.SECURITY_REVIEW,
                SecurityReport.of(SecurityReport.BASELINE, new SecurityReview("clear", 0.9, List.of(), List.of(),
                        List.of())));
        board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.ARCHITECTURE_SELECT, 1)),
                AgentId.ARCHITECTURE_SELECT, new Selection("primary", List.of(), false));
        board.recordFailure(AttemptContext.first(StepKey.of(AgentId.SECURITY_REVIEW, 2)), AgentId.SECURITY_REVIEW,
                new com.davidparry.factory.domain.agent.StepFailure.Fatal("judge-unavailable", "down"));

        AssuranceBoard.Summary summary = AssuranceBoard.summary(board, JsonFixtures.codec());

        assertThat(summary.assured()).isTrue();
        assertThat(summary.judgments()).containsExactly(judged);
        assertThat(summary.violations()).containsExactly(violation);
        assertThat(summary.security()).hasSize(1);
        assertThat(summary.selections()).hasSize(1);
        assertThat(AssuranceBoard.assured(board.view())).isTrue();
    }

    @Test
    void aReviewTheAgentRecordedIsReadAsTheCheckpointReport() {
        RunBoard board = new RunBoard(new InMemoryMemoryStore(Clock.systemUTC()), JsonFixtures.codec(),
                new WorkId("REQ-8"));
        board.recordSuccess(AttemptContext.first(StepKey.of(new AgentId("security.review.design"), 1)),
                AgentId.SECURITY_REVIEW, new SecurityReview("noted", 0.8, List.of(), List.of(), List.of()));
        board.recordSuccess(AttemptContext.first(StepKey.of(AgentId.SECURITY_REVIEW, 1)), AgentId.SECURITY_REVIEW,
                new SecurityReview("plain", 0.7, List.of(), List.of(), List.of()));

        AssuranceBoard.Summary summary = AssuranceBoard.summary(board, JsonFixtures.codec());

        assertThat(summary.security()).extracting(SecurityReport::checkpoint)
                .containsExactly(SecurityReport.DESIGN, SecurityReport.BASELINE);
        assertThat(AssuranceBoard.checkpoint("security.review.design#1")).isEqualTo(SecurityReport.DESIGN);
        assertThat(AssuranceBoard.checkpoint("security.review")).isEqualTo(SecurityReport.BASELINE);
    }
}
