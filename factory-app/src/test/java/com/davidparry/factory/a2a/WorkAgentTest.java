package com.davidparry.factory.a2a;

import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.adapter.memory.JsonMemoryCodec;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.domain.testing.ArchitectureReview;
import com.davidparry.factory.domain.testing.RedTests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class WorkAgentTest {

    @Test
    void aRunThatEndedNamesItsWorkStatusAndAnyReasonWithoutAStackTrace() {
        WorkAgent.RunEnded stopped = new WorkAgent.RunEnded(
                new WorkAgent.Pass("REQ-1", RunStatus.TERMINATED, "kill-switch"));
        WorkAgent.RunEnded failed = new WorkAgent.RunEnded(new WorkAgent.Pass("REQ-2", RunStatus.FAILED, null));

        assertThat(stopped).hasMessage("Run REQ-1 ended terminated (kill-switch)");
        assertThat(failed).hasMessage("Run REQ-2 ended failed");
        assertThat(failed.getStackTrace()).isEmpty();
    }

    @Test
    void aCompletedRunAnswersWithEachStepsNewestRoundAndTheReviewsThatApprovedIt() {
        RunBoard board = new RunBoard(new InMemoryMemoryStore(Clock.systemUTC()),
                new JsonMemoryCodec(JsonMapper.builder().build()), new WorkId("REQ-1"));
        ComponentDraft drafted = ComponentDraft.named("one", "ledger");
        ComponentDraft redrafted = ComponentDraft.named("two", "ledger");
        DesignReview designed = new DesignReview(DesignReview.APPROVED, List.of(), false);
        RedTests first = new RedTests(List.of(), List.of(new RedTests.Stub("shop", ".", "com.shop.Charger", "class",
                List.of(), List.of(), List.of())), null);
        RedTests second = new RedTests(List.of(), List.of(), null);
        ArchitectureReview approved = new ArchitectureReview(ArchitectureReview.APPROVED, List.of(), false);
        recorded(board, AgentId.DESIGN_COMPONENTS, 1, drafted);
        recorded(board, AgentId.ARCHITECTURE_DESIGN_REVIEW, 1, new DesignReview(DesignReview.REVISE,
                List.of(new DesignReview.Finding("component", "ledger", "AC-1", "duplicates-existing",
                        "The ledger already records charges.", "Use the ledger.")), false));
        recorded(board, AgentId.DESIGN_COMPONENTS, 2, redrafted);
        recorded(board, AgentId.ARCHITECTURE_DESIGN_REVIEW, 2, designed);
        recorded(board, AgentId.TESTS_UNIT, 1, first);
        recorded(board, AgentId.ARCHITECTURE_REVIEW, 1, new ArchitectureReview(ArchitectureReview.REVISE,
                List.of(new ArchitectureReview.Finding("stub", "com.shop.Charger", "REQ-1", "belongs-on-existing-type",
                        "The ledger records charges.", "Add record to the ledger.", "com.shop.Ledger")), false));
        recorded(board, AgentId.TESTS_UNIT, 2, second);
        recorded(board, AgentId.ARCHITECTURE_REVIEW, 2, approved);

        assertThat(WorkAgent.design(board).outputs()).extracting(WorkAgent.Output::step, WorkAgent.Output::value)
                .containsExactly(tuple("design.components", redrafted), tuple("architecture.design-review", designed),
                        tuple("tests.unit", second), tuple("architecture.review", approved));
    }

    private static void recorded(RunBoard board, AgentId agent, int round, Object output) {
        board.recordSuccess(AttemptContext.first(StepKey.of(agent, round)), agent, output);
    }
}
