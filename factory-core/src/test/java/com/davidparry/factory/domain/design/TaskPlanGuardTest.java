package com.davidparry.factory.domain.design;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepAttempt;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.MemoryCodec;
import com.davidparry.factory.domain.memory.MemoryId;
import com.davidparry.factory.domain.memory.Producer;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskPlanGuardTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private static final ComponentDraft REFUNDS = new ComponentDraft(List.of(
            new ComponentDraft.Component("refunds", "Refund Service", "refunds payments", List.of("AC-2", "AC-1")),
            new ComponentDraft.Component("audit", "Audit Logger", "records refunds", List.of("AC-3"))), "why");

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final MemoryCodec codec = JsonFixtures.codec();

    private final TaskPlanGuard guard = new TaskPlanGuard(this.codec);

    @Test
    void verifyWithoutABoardFails() {
        assertThatThrownBy(() -> this.guard.verify(plan("AC-1"))).isInstanceOf(StepFailureException.class)
                .extracting(ex -> ((StepFailureException) ex).failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.TRACEABILITY, "the task plan needs the board"));
    }

    @Test
    void aMissingComponentDraftFails() {
        assertThatThrownBy(() -> this.guard.verify(plan("AC-1"), board())).isInstanceOf(StepFailureException.class)
                .extracting(ex -> ((StepFailureException) ex).failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.TRACEABILITY, "the component draft is missing"));
    }

    @Test
    void tasksThatCiteIdsOnEveryComponentPass() {
        drafted(REFUNDS);
        TaskPlan plan = plan("AC-1", "AC-3", "AC-1");

        assertThat(this.guard.verify(plan, board())).isEqualTo(plan);
    }

    @Test
    void aTaskCitingAnIdNoComponentCitesFailsNamingTheIdsItMayCite() {
        drafted(REFUNDS);

        assertThatThrownBy(() -> this.guard.verify(plan("AC-1", "REQ-1"), board()))
                .isInstanceOf(StepFailureException.class)
                .extracting(ex -> ((StepFailureException) ex).failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.TRACEABILITY,
                        "t2 cites REQ-1, which no component cites; cite one of AC-1, AC-2, AC-3"));
    }

    @Test
    void theNewestSuccessfulDraftIsTheOneTheTasksMustCite() {
        drafted(ComponentDraft.named("billing", "Billing"));
        drafted(REFUNDS);

        assertThat(this.guard.verify(plan("AC-3"), board())).isEqualTo(plan("AC-3"));
        assertThatThrownBy(() -> this.guard.verify(plan("AC-9"), board()))
                .isInstanceOf(StepFailureException.class)
                .extracting(ex -> ((StepFailureException) ex).failure())
                .isEqualTo(new StepFailure.Semantic(ReasonCode.TRACEABILITY,
                        "t1 cites AC-9, which no component cites; cite one of AC-1, AC-2, AC-3"));
    }

    private static TaskPlan plan(String... ids) {
        List<TaskPlan.Task> tasks = new ArrayList<>();
        for (int i = 0; i < ids.length; i++) {
            tasks.add(new TaskPlan.Task("t" + (i + 1), ids[i], "task " + (i + 1)));
        }
        return new TaskPlan(tasks);
    }

    private BoardView board() {
        return new BoardView(this.memory, this.codec, WORK);
    }

    private void drafted(ComponentDraft draft) {
        StepAttempt record = StepAttempt.succeeded(AttemptContext.first(StepKey.of(AgentId.DESIGN_COMPONENTS, 1)),
                AgentId.DESIGN_COMPONENTS, this.codec.typeOf(ComponentDraft.class), this.codec.encode(draft));
        this.memory.append(WORK, this.memory.head(WORK), Producer.agent(AgentId.DESIGN_COMPONENTS.value()),
                List.of(this.codec.entry(MemoryId.ATTEMPTS, record)));
    }
}
