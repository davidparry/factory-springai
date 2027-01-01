package com.davidparry.factory.adapter.graph;

import java.time.Clock;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.HumanOutcome;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.delivery.DeliveryBrief;
import com.davidparry.factory.domain.delivery.DeliveryBuild;
import com.davidparry.factory.domain.delivery.DeliveryEvidence;
import com.davidparry.factory.domain.delivery.DeliveryReview;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.domain.testing.TestRun;

import static com.davidparry.factory.adapter.graph.DeliveryFixtures.ID;
import static com.davidparry.factory.adapter.graph.DeliveryFixtures.RED;
import static com.davidparry.factory.adapter.graph.DeliveryFixtures.RED_TREE;
import static com.davidparry.factory.adapter.graph.DeliveryFixtures.REPO;
import static com.davidparry.factory.adapter.graph.DeliveryFixtures.TEST;
import static com.davidparry.factory.adapter.graph.DeliveryFixtures.TEST_PATH;
import static com.davidparry.factory.adapter.graph.DeliveryFixtures.UNIT;
import static com.davidparry.factory.adapter.graph.DeliveryFixtures.approvedTests;
import static com.davidparry.factory.adapter.graph.DeliveryFixtures.board;
import static com.davidparry.factory.adapter.graph.DeliveryFixtures.brief;
import static com.davidparry.factory.adapter.graph.DeliveryFixtures.edit;
import static com.davidparry.factory.adapter.graph.DeliveryFixtures.observed;
import static com.davidparry.factory.adapter.graph.DeliveryFixtures.passingBuild;
import static com.davidparry.factory.adapter.graph.DeliveryFixtures.rerun;
import static com.davidparry.factory.adapter.graph.DeliveryFixtures.review;
import static org.assertj.core.api.Assertions.assertThat;

class DeliveryRouteTest {

    private static final DeliveryBrief BRIEF = brief(RED_TREE, List.of(RED));
    private static final DevelopmentDraft.Edit EDIT = edit("class Ledger { int charges; }");
    private static final DeliveryEvidence APPLIED = new DeliveryEvidence("candidate", List.of(observed(EDIT)));
    private static final DevelopmentDraft CANDIDATE = new DevelopmentDraft(List.of(EDIT), null, APPLIED);
    private static final DeliveryReview APPROVED = review(true, "The ledger keeps the charge.");
    private static final DeliveryBuild GREEN = DeliveryBuild.check(APPLIED.fingerprint(), List.of(RED),
            List.of(passingBuild(TEST)));

    private final RunBoard board = board(Clock.systemUTC());

    @Test
    void onlyObservedChangesIndependentBuildAndFinalApprovalAdvanceDelivery() {
        long reviewed = approvedTests(this.board, 1);
        assertThat(step(next(reviewed), AgentId.DEVELOPMENT_IMPLEMENT, 1, DevelopmentDraft.class)).isEqualTo(BRIEF);

        record(AgentId.DEVELOPMENT_IMPLEMENT, 1, new DevelopmentDraft(List.of(EDIT), null, null));
        assertThat(step(next(reviewed), AgentId.DEVELOPMENT_IMPLEMENT, 1, DevelopmentDraft.class)).isEqualTo(BRIEF);

        this.board.replaceSuccess(AttemptContext.first(StepKey.of(AgentId.DEVELOPMENT_IMPLEMENT, 1)),
                AgentId.DEVELOPMENT_IMPLEMENT, CANDIDATE);
        DeliveryBrief built = step(next(reviewed), AgentId.BUILD_CHECK, 1, DeliveryBuild.class);
        assertThat(built.evidence()).isEqualTo(APPLIED);
        assertThat(built.build()).isNull();

        record(AgentId.BUILD_CHECK, 1, GREEN);
        DeliveryBrief judge = step(next(reviewed), AgentId.DEVELOPMENT_VALIDATE, 1, DeliveryReview.class);
        assertThat(judge.evidence()).isEqualTo(APPLIED);
        assertThat(judge.build()).isNull();

        record(AgentId.DEVELOPMENT_VALIDATE, 1, APPROVED);
        DeliveryBrief architect = step(next(reviewed), AgentId.ARCHITECTURE_DELIVERY_REVIEW, 1, DeliveryReview.class);
        assertThat(architect.evidence()).isEqualTo(APPLIED);
        assertThat(architect.build()).isEqualTo(GREEN);

        record(AgentId.ARCHITECTURE_DELIVERY_REVIEW, 1, APPROVED);
        assertThat(next(reviewed).route()).isEqualTo(FactoryRoute.Route.to(FactoryRoute.COMPLETE,
                "verified-delivery"));
        assertThat(DeliveryRoute.testFeedback(this.board, 1)).isEmpty();
    }

    @Test
    void anAssuredGreenBuildIsHeldAtTheCodeCheckpoint() {
        long reviewed = approvedTests(this.board, 1);
        com.davidparry.factory.adapter.assurance.AssuranceBoard.record(this.board,
                com.davidparry.factory.testsupport.JsonFixtures.codec(),
                com.davidparry.factory.domain.assurance.Assured.CURRENT);
        record(AgentId.DEVELOPMENT_IMPLEMENT, 1, CANDIDATE);
        record(AgentId.BUILD_CHECK, 1, GREEN);

        assertThat(next(reviewed).route().step().key())
                .isEqualTo(AssuredRoute.key(com.davidparry.factory.domain.assurance.SecurityReport.CODE, 1));

        this.board.recordSuccess(AttemptContext.first(AssuredRoute.key(
                com.davidparry.factory.domain.assurance.SecurityReport.CODE, 1)), AgentId.SECURITY_REVIEW,
                com.davidparry.factory.domain.assurance.SecurityReport.of(
                        com.davidparry.factory.domain.assurance.SecurityReport.CODE,
                        new com.davidparry.factory.domain.assurance.SecurityReview("clear", 0.9, List.of(), List.of(),
                                List.of())));
        assertThat(step(next(reviewed), AgentId.DEVELOPMENT_VALIDATE, 1, DeliveryReview.class).evidence())
                .isEqualTo(APPLIED);
    }

    @ParameterizedTest
    @MethodSource("unverifiedInputs")
    void incompleteOrUnverifiedRedEvidenceCannotStartDelivery(DeliveryBrief input) {
        long reviewed = approvedTests(this.board, 1);

        assertThat(DeliveryRoute.next(this.board, RunLimits.defaults(), reviewed, input).route())
                .isEqualTo(FactoryRoute.Route.to(FactoryRoute.ESCALATE, "delivery-unverified"));
    }

    private static Stream<DeliveryBrief> unverifiedInputs() {
        return Stream.of(brief(" ", List.of(RED)), brief(RED_TREE, List.of()),
                brief(RED_TREE, List.of(RED, TestRun.unverified("api", UNIT, TestRun.RED, List.of("JDK unavailable")))),
                brief(RED_TREE, List.of(new TestRun(REPO, UNIT, TestRun.RED, TestRun.FAILED, false, 1,
                        1, 1, 0, 0, RED.outcomes(), "did not compile"))),
                brief(RED_TREE, List.of(new TestRun(REPO, UNIT, TestRun.RED, TestRun.FAILED, true, 1,
                        1, 1, 0, 0, List.of(), "missing failure identity"))));
    }

    @Test
    void unavailableBuildEscalatesEvenWhenTheJudgeApproves() {
        long reviewed = approvedTests(this.board, 1);
        record(AgentId.DEVELOPMENT_IMPLEMENT, 1, CANDIDATE);
        record(AgentId.BUILD_CHECK, 1, DeliveryBuild.check(APPLIED.fingerprint(), List.of(RED),
                List.of(TestRun.unverified(REPO, UNIT, TestRun.BUILD, List.of("JDK unavailable")))));

        assertThat(next(reviewed).route()).isEqualTo(FactoryRoute.Route.to(FactoryRoute.ESCALATE,
                "delivery-unverified"));
    }

    @Test
    void architectAndJudgeFindingsEachSpendARoundAndTheArchitectFindingReachesTheNextDeveloper() {
        long reviewed = approvedTests(this.board, 1);
        record(AgentId.DEVELOPMENT_IMPLEMENT, 1, CANDIDATE);
        record(AgentId.BUILD_CHECK, 1, GREEN);
        record(AgentId.DEVELOPMENT_VALIDATE, 1, APPROVED);
        DeliveryReview architect = review(false, "Store the charge on the existing ledger.");
        record(AgentId.ARCHITECTURE_DELIVERY_REVIEW, 1, architect);

        DeliveryBrief retry = step(next(reviewed), AgentId.DEVELOPMENT_IMPLEMENT, 2, DevelopmentDraft.class);
        assertThat(retry.notes()).containsExactly("The delivery architect found: " + architect.findings());
        assertThat(retry.evidence()).isNull();
        assertThat(retry.build()).isNull();

        record(AgentId.DEVELOPMENT_IMPLEMENT, 2, CANDIDATE);
        record(AgentId.BUILD_CHECK, 2, GREEN);
        record(AgentId.DEVELOPMENT_VALIDATE, 2, review(false, "The charge is still lost."));
        assertThat(next(reviewed).route()).isEqualTo(FactoryRoute.Route.to(FactoryRoute.ROUNDS_EXHAUSTED,
                "delivery-rounds"));
    }

    @Test
    void judgeFindingsAndTheHumanRerunNoteReachTheDeveloperInTheSameSecondRound() {
        long reviewed = approvedTests(this.board, 1);
        record(AgentId.DEVELOPMENT_IMPLEMENT, 1, CANDIDATE);
        record(AgentId.BUILD_CHECK, 1, GREEN);
        DeliveryReview judge = review(false, "Do not accept an empty amount.");
        record(AgentId.DEVELOPMENT_VALIDATE, 1, judge);
        record(AgentId.DEVELOPMENT_IMPLEMENT, 2, CANDIDATE);
        rerun(this.board, StepKey.of(AgentId.DEVELOPMENT_IMPLEMENT, 2), HumanOutcome.NEEDS_INFO,
                "Check the amount before storing it.");

        DeliveryBrief retry = step(next(reviewed), AgentId.DEVELOPMENT_IMPLEMENT, 2, DevelopmentDraft.class);
        assertThat(retry.notes()).containsExactly("The implementation judge found: " + judge.findings(),
                "Check the amount before storing it.");
        assertThat(this.board.attempts(StepKey.of(AgentId.DEVELOPMENT_IMPLEMENT, 2))).hasSize(1);
    }

    @Test
    void aNewTestApprovalDoesNotRecycleAnEarlierDeliveryRoundEvenAfterItWasReopened() {
        long first = approvedTests(this.board, 1);
        var blocked = new DevelopmentDraft.Blocker(DevelopmentDraft.Target.TEST, REPO, TEST_PATH,
                "Assert the stored total.");
        record(AgentId.DEVELOPMENT_IMPLEMENT, 1, new DevelopmentDraft(List.of(), blocked, null));
        assertThat(next(first)).isEqualTo(new DeliveryRoute.Next(null, blocked));
        assertThat(DeliveryRoute.testFeedback(this.board, 1)).contains(blocked);

        rerun(this.board, StepKey.of(AgentId.DEVELOPMENT_IMPLEMENT, 1), HumanOutcome.PROCEED, "");
        long second = approvedTests(this.board, 2);

        assertThat(step(next(second), AgentId.DEVELOPMENT_IMPLEMENT, 2, DevelopmentDraft.class).notes()).isEmpty();
        assertThat(DeliveryRoute.testFeedback(this.board, 2)).isEmpty();
        assertThat(DeliveryRoute.testFeedback(this.board, 3)).isEmpty();
    }

    @Test
    void aRequirementBlockEscalatesInsteadOfRewindingTests() {
        long reviewed = approvedTests(this.board, 1);
        var blocked = new DevelopmentDraft.Blocker(DevelopmentDraft.Target.REQUIREMENT, REPO, ID,
                "Specify the currency.");
        this.board.recordFailure(AttemptContext.first(StepKey.of(AgentId.DEVELOPMENT_IMPLEMENT, 1)),
                AgentId.DEVELOPMENT_IMPLEMENT, new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, "not a blocker"));
        record(AgentId.DEVELOPMENT_IMPLEMENT, 1, new DevelopmentDraft(List.of(), blocked, null));

        assertThat(next(reviewed).route()).isEqualTo(FactoryRoute.Route.to(FactoryRoute.ESCALATE,
                "requirements-blocked"));
        assertThat(DeliveryRoute.testFeedback(this.board, 1)).isEmpty();
    }

    private DeliveryRoute.Next next(long reviewed) {
        return DeliveryRoute.next(this.board, RunLimits.defaults(), reviewed, BRIEF);
    }

    private void record(AgentId agent, int round, Object output) {
        this.board.recordSuccess(AttemptContext.first(StepKey.of(agent, round)), agent, output);
    }

    private static DeliveryBrief step(DeliveryRoute.Next next, AgentId id, int round, Class<?> type) {
        assertThat(next.testBlocker()).isNull();
        assertThat(next.route().node()).isEqualTo(id.value());
        FactoryRoute.Step<?, ?> step = next.route().step();
        assertThat(step.key()).isEqualTo(StepKey.of(id, round));
        assertThat(step.agent()).isEqualTo(id);
        assertThat(step.inputType()).isEqualTo(DeliveryBrief.class);
        assertThat(step.outputType()).isEqualTo(type);
        return (DeliveryBrief) step.input();
    }
}
