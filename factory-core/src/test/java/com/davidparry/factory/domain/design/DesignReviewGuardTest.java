package com.davidparry.factory.domain.design;

import java.time.Clock;
import java.util.List;
import java.util.function.Supplier;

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
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class DesignReviewGuardTest {

    private static final WorkId WORK = new WorkId("REQ-1");

    private static final ComponentDraft OLDER = new ComponentDraft(List.of(
            new ComponentDraft.Component("ledger", "Ledger", "keeps charges", List.of("AC-1"))), "why");

    private static final ComponentDraft DRAFT = new ComponentDraft(List.of(
            new ComponentDraft.Component("billing", "Billing", "charges and mails receipts", List.of("AC-1", "AC-2")),
            new ComponentDraft.Component("audit", "Audit", "records charges", List.of("AC-3"))), "why");

    private static final TaskPlan PLAN = new TaskPlan(List.of(new TaskPlan.Task("t1", "AC-1", "charge"),
            new TaskPlan.Task("t2", "AC-2", "mail a receipt")));

    private final InMemoryMemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final MemoryCodec codec = JsonFixtures.codec();

    private final DesignReviewGuard guard = new DesignReviewGuard(this.codec);

    private static DesignReview.Finding finding(String target, String ref, String requirementId, String kind) {
        return new DesignReview.Finding(target, ref, requirementId, kind, "It does two things.", "Split it.");
    }

    private static DesignReview revise(DesignReview.Finding... findings) {
        return new DesignReview(DesignReview.REVISE, List.of(findings), false);
    }

    @Test
    void anApprovalOrFindingsOnTheNewestDesignKeepTheVerdictAndDropTheAgentsFinalMark() {
        succeeded(AgentId.DESIGN_COMPONENTS, 1, OLDER);
        succeeded(AgentId.DESIGN_TASK_PLAN, 1, new TaskPlan(List.of(new TaskPlan.Task("old", "AC-1", "keep"))));
        succeeded(AgentId.DESIGN_COMPONENTS, 2, DRAFT);
        succeeded(AgentId.DESIGN_TASK_PLAN, 2, PLAN);
        DesignReview approved = new DesignReview(" approved ", null, true);
        DesignReview revised = revise(finding("component", "billing", "AC-2", "mixed-responsibilities"),
                finding("task", "t2", "AC-2", "wrong-place"), finding("task", "audit", "AC-3", "missing-task"));

        assertThat(this.guard.verify(approved, board())).isEqualTo(new DesignReview("approved", List.of(), false));
        assertThat(this.guard.verify(revised.marked(true), board())).isEqualTo(revised);
        assertThat(this.guard.checks()).containsExactly(DesignReviewGuard.CHECK);
        assertThat(DesignReviewGuard.CHECK.value()).isEqualTo("design-review-guard");
        assertThatNullPointerException().isThrownBy(() -> new DesignReviewGuard(null));
        assertThatNullPointerException().isThrownBy(() -> this.guard.verify(approved, null));
        assertThatNullPointerException().isThrownBy(() -> this.guard.verify(null)).withMessage("review");
    }

    @Test
    void theShapeOfTheReviewIsCheckedWithoutTheBoard() {
        assertThat(rejection(() -> this.guard.verify(new DesignReview("maybe", List.of(), false))))
                .isEqualTo("the verdict is approved or revise, not \"maybe\"");
        assertThat(rejection(() -> this.guard.verify(new DesignReview("approved", List.of(finding("task", "t1", "AC-1",
                "extra-task")), false))))
                .isEqualTo("an approved review has no findings; give revise with them, or approve with none");
        assertThat(rejection(() -> this.guard.verify(revise())))
                .isEqualTo("a review that asks for changes names at least one finding");
        assertThat(rejection(() -> this.guard.verify(revise(finding("stub", "x", "AC-1", "wrong-place")))))
                .isEqualTo("a finding is about one of component, task, not \"stub\"");
        assertThat(rejection(() -> this.guard.verify(revise(finding("component", "billing", "AC-1", "extra-task")))))
                .isEqualTo("a finding about a component is one of extra-component, missing-component,"
                        + " mixed-responsibilities, duplicates-existing, wrong-boundary, forbidden-dependency,"
                        + " unhandled-state, unhandled-failure, unmet-security, not \"extra-task\"");
        assertThat(rejection(() -> this.guard.verify(revise(finding("task", "t1", "AC-1", "wrong-boundary")))))
                .isEqualTo("a finding about a task is one of missing-task, extra-task, not-tied, wrong-place, not"
                        + " \"wrong-boundary\"");
        for (DesignReview.Finding blank : List.of(finding("task", "", "AC-1", "extra-task"),
                new DesignReview.Finding("task", "t1", " ", "extra-task", "p", "c"),
                new DesignReview.Finding("task", "t1", "AC-1", "extra-task", "", "c"),
                new DesignReview.Finding("task", "t1", "AC-1", "extra-task", "p", null))) {
            assertThat(rejection(() -> this.guard.verify(revise(blank)))).endsWith("needs what it points at, the"
                    + " requirement it concerns, the problem and the change");
        }
        assertThat(rejection(() -> this.guard.verify(revise(finding("task", "t1", "AC-1", "extra-task"),
                finding("task", "t1", "AC-2", "extra-task")))))
                .isEqualTo("the extra-task finding on t1 is given twice");
    }

    @Test
    void eachFindingPointsAtTheNewestDraftAndPlanAndCitesARequirementTheDraftCites() {
        succeeded(AgentId.DESIGN_COMPONENTS, 1, DRAFT);
        succeeded(AgentId.DESIGN_TASK_PLAN, 1, PLAN);
        succeeded(AgentId.DESIGN_COMPONENTS, 2, OLDER);

        assertThat(rejection(() -> this.guard.verify(revise(finding("component", "billing", "AC-1",
                "wrong-boundary")), board())))
                .isEqualTo("the wrong-boundary finding points at \"billing\", which the component draft does not hold;"
                        + " name one of ledger");
        assertThat(rejection(() -> this.guard.verify(revise(finding("task", "t9", "AC-1", "not-tied")), board())))
                .isEqualTo("the not-tied finding points at \"t9\", which the task plan does not hold; name one of t1, t2");
        assertThat(rejection(() -> this.guard.verify(revise(finding("task", "t1", "AC-1", "missing-task")), board())))
                .isEqualTo("the missing-task finding points at \"t1\", which the component draft does not hold; a"
                        + " missing task points at the component that cites its criterion, name one of ledger");
        assertThat(rejection(() -> this.guard.verify(revise(finding("component", "ledger", "AC-2",
                "duplicates-existing")), board())))
                .isEqualTo("the finding on ledger cites AC-2, which no component cites; cite one of AC-1");
        assertThat(this.guard.verify(revise(finding("component", "ledger", "AC-1", "duplicates-existing"),
                finding("task", "t2", "AC-1", "wrong-place")), board()).findings()).hasSize(2);
    }

    @Test
    void findingsNeedADraftToPointAtAndAPlanToNameATaskOn() {
        assertThat(rejection(() -> this.guard.verify(revise(finding("component", "billing", "AC-1",
                "extra-component")), board())))
                .isEqualTo("the component draft is missing");
        assertThat(this.guard.verify(new DesignReview("approved", List.of(), false), board()).approved())
                .as("an approval needs nothing on the board").isTrue();

        succeeded(AgentId.DESIGN_COMPONENTS, 1, DRAFT);
        assertThat(rejection(() -> this.guard.verify(revise(finding("task", "t1", "AC-1", "extra-task")), board())))
                .isEqualTo("the extra-task finding points at \"t1\", which the task plan does not hold; name one of none");
    }

    private static String rejection(Supplier<?> call) {
        try {
            call.get();
        }
        catch (StepFailureException refused) {
            assertThat(refused.failure().reason()).isEqualTo(ReasonCode.SCHEMA_INVALID.code());
            assertThat(refused.failure()).isInstanceOf(StepFailure.Semantic.class);
            return refused.failure().detail();
        }
        throw new AssertionError("the guard accepted the review");
    }

    private BoardView board() {
        return new BoardView(this.memory, this.codec, WORK);
    }

    private void succeeded(AgentId agent, int round, Object output) {
        StepAttempt record = StepAttempt.succeeded(AttemptContext.first(StepKey.of(agent, round)), agent,
                this.codec.typeOf(output.getClass()), this.codec.encode(output));
        this.memory.append(WORK, this.memory.head(WORK), Producer.agent(agent.value()),
                List.of(this.codec.entry(MemoryId.ATTEMPTS, record)));
    }
}
