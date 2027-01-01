package com.davidparry.factory.adapter.graph;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.HumanOutcome;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.RunBudget;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.delivery.DeliveryBrief;
import com.davidparry.factory.domain.delivery.DeliveryBuild;
import com.davidparry.factory.domain.delivery.DeliveryChecks;
import com.davidparry.factory.domain.delivery.DeliveryEvidence;
import com.davidparry.factory.domain.delivery.DeliveryReview;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.delivery.RequirementRevision;
import com.davidparry.factory.domain.memory.BoardView;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.readiness.SessionRepositories;
import com.davidparry.factory.domain.run.HumanDecision;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.testing.ProjectFacts;
import com.davidparry.factory.domain.testing.SpecRequirement;
import com.davidparry.factory.domain.testing.TestRun;

/** Applies and verifies a single candidate in the run's checkouts. Models never write or run a command. */
final class DeliverySteps {

    static final Set<AgentId> STEPS = Set.of(AgentId.DEVELOPMENT_IMPLEMENT, AgentId.DEVELOPMENT_VALIDATE,
            AgentId.BUILD_CHECK, AgentId.ARCHITECTURE_DELIVERY_REVIEW);

    private static final AgentId REVISION = new AgentId("requirements.revision");

    private final GraphRunDriver.Wiring wiring;
    private final RunBoard board;
    private final SessionRepositories repositories;
    private final List<ContextId> contexts;

    DeliverySteps(GraphRunDriver.Wiring wiring, RunBoard board, List<ContextId> contexts) {
        this.wiring = wiring;
        this.board = board;
        this.repositories = wiring.repositories();
        this.contexts = contexts;
    }

    @Nullable Object attempt(FactoryRoute.Step<?, ?> step, AttemptContext attempt) {
        DeliveryBrief route = (DeliveryBrief) step.input();
        DeliveryBrief brief = route.with(requirements(route), route.project(), route.notes());
        if (AgentId.DEVELOPMENT_IMPLEMENT.equals(step.agent())) {
            return implement(brief, attempt);
        }
        DeliveryEvidence evidence = Objects.requireNonNull(brief.evidence());
        sameCheckout(evidence.fingerprint());
        if (AgentId.BUILD_CHECK.equals(step.agent())) {
            return build(brief, evidence, attempt);
        }
        if (AgentId.DEVELOPMENT_VALIDATE.equals(step.agent())) {
            brief = new DeliveryBrief(brief.story(), brief.design(), brief.scenarios(), brief.tests(),
                    brief.requirements(), brief.project(), brief.notes(), brief.redFingerprint(), evidence,
                    DeliveryRoute.output(this.board, StepKey.of(AgentId.BUILD_CHECK, step.key().round()),
                            DeliveryBuild.class).orElse(null));
        }
        DeliveryReview review = call(step.agent(), brief, DeliveryReview.class, attempt);
        if (review != null) {
            review = DeliveryChecks.review(brief, evidence, review);
            screen(review.toString());
            sameCheckout(evidence.fingerprint());
            this.board.recordSuccess(attempt, step.agent(), review);
        }
        return review;
    }

    private List<SpecRequirement> requirements(DeliveryBrief brief) {
        Set<String> reviewed = new LinkedHashSet<>();
        brief.tests().runs().forEach(run -> reviewed.add(run.repository()));
        return this.repositories.written(this.board.view()).stream()
                .filter(requirement -> reviewed.contains(requirement.repository())).toList();
    }

    private @Nullable DevelopmentDraft implement(DeliveryBrief brief, AttemptContext attempt) {
        rollbackCandidates();
        if (revised(attempt)) {
            return new DevelopmentDraft(List.of(), null, null);
        }
        sameCheckout(brief.redFingerprint());
        DevelopmentDraft draft = call(AgentId.DEVELOPMENT_IMPLEMENT, brief, DevelopmentDraft.class, attempt);
        if (draft == null) {
            return null;
        }
        DeliveryChecks.draft(brief, draft);
        if (draft.blocker() != null) {
            screen(draft.blocker().feedback());
            return record(attempt, new DevelopmentDraft(List.of(), draft.blocker(), null));
        }
        this.repositories.beginTests(this.board.view(), attempt.step());
        try {
            sameCheckout(brief.redFingerprint());
            DeliveryEvidence applied = this.repositories.applyDelivery(this.board.view(), draft);
            if (applied.fingerprint().equals(brief.redFingerprint()) || applied.changes().size() != draft.edits().size()
                    || draft.edits().stream().anyMatch(edit -> applied.changes().stream().noneMatch(change ->
                            matches(edit, change)))) {
                throw invalid("The actual changes do not match the proposed files");
            }
            screen(applied.toString());
            return record(attempt, new DevelopmentDraft(draft.edits(), null, applied));
        }
        catch (RuntimeException failure) {
            this.repositories.takeBack(this.board.view(), attempt.step());
            throw failure;
        }
    }

    private static boolean matches(DevelopmentDraft.Edit edit, DeliveryEvidence.Change change) {
        return change.repository().equals(edit.repository()) && change.unit().equals(edit.unit())
                && change.path().equals(edit.path()) && change.after().equals(edit.content())
                && !Objects.equals(change.before(), change.after()) && change.requirementIds().equals(edit.requirementIds());
    }

    private DevelopmentDraft record(AttemptContext attempt, DevelopmentDraft draft) {
        this.board.recordSuccess(attempt, AgentId.DEVELOPMENT_IMPLEMENT, draft);
        return draft;
    }

    private DeliveryBuild build(DeliveryBrief brief, DeliveryEvidence evidence, AttemptContext attempt) {
        List<TestRun> runs = new ArrayList<>();
        for (TestRun red : brief.tests().runs()) {
            ProjectFacts.Target target = brief.project().target(red.repository(), red.unit()).orElseThrow(
                    () -> invalid("The build target no longer matches the RED run"));
            TestRun run = this.repositories.verifyDelivery(this.board.view(), target);
            screen(run.toString());
            sameCheckout(evidence.fingerprint());
            this.board.recordTestRun(run);
            runs.add(run);
        }
        DeliveryBuild built = DeliveryBuild.check(evidence.fingerprint(), brief.tests().runs(), runs);
        this.board.recordSuccess(attempt, AgentId.BUILD_CHECK, built);
        return built;
    }

    /** A human replaces the blocked requirement's criteria; the usual catalog confirm gate reads it next. */
    private boolean revised(AttemptContext attempt) {
        Optional<HumanDecision> response = this.board.lastRerun(attempt.step())
                .filter(decision -> HumanOutcome.NEEDS_INFO.code().equals(decision.outcome()));
        if (response.isEmpty()) {
            return false;
        }
        DevelopmentDraft.Blocker blocker = this.board.attempts(attempt.step()).reversed().stream()
                .filter(recorded -> recorded.attempt().succeeded())
                .map(recorded -> this.board.output(recorded, DevelopmentDraft.class).blocker())
                .filter(Objects::nonNull).findFirst().orElse(null);
        if (blocker == null || blocker.target() != DevelopmentDraft.Target.REQUIREMENT) {
            return false;
        }
        HumanDecision decision = response.get();
        List<String> criteria = RequirementRevision.replacementCriteria(decision.note());
        if (criteria.isEmpty()) {
            throw invalid(RequirementRevision.CRITERIA_REQUIRED);
        }
        RequirementRevision revision = new RequirementRevision(decision.request(), blocker.repository(), blocker.ref(),
                criteria);
        screen(revision.instruction());
        rollBackTests();
        StepKey journal = StepKey.of(REVISION, attempt.step().round());
        BoardView view = this.board.view();
        this.repositories.beginTests(view, journal);
        try {
            this.repositories.reviseRequirement(view, revision);
            this.board.recordRevision(revision);
        }
        catch (RuntimeException failure) {
            this.repositories.takeBack(view, journal);
            throw failure;
        }
        return true;
    }

    private void rollBackTests() {
        for (int round = this.wiring.limits().maxReviewRounds(); round >= 1; round--) {
            this.repositories.takeBack(this.board.view(), StepKey.of(AgentId.TESTS_UNIT, round));
            this.repositories.takeBack(this.board.view(), StepKey.of(AgentId.TESTS_SCENARIOS, round));
        }
    }

    /** The complete node writes catalog state only while the exact GREEN, reviewed candidate is still present. */
    void deliver() {
        int round = this.board.attempts().reversed().stream()
                .filter(item -> item.attempt().succeeded() && item.attempt().agent()
                        .equals(AgentId.ARCHITECTURE_DELIVERY_REVIEW.value()))
                .map(item -> new StepKey(item.attempt().step()).round()).findFirst().orElseThrow();
        DeliveryBuild build = DeliveryRoute.output(this.board, StepKey.of(AgentId.BUILD_CHECK, round),
                DeliveryBuild.class).orElseThrow();
        BoardView view = this.board.view();
        StepKey key = StepKey.of(AgentId.ARCHITECTURE_DELIVERY_REVIEW, round);
        // A crash mid-mark may have changed the catalog. Undo that journal before checking the build snapshot.
        this.repositories.beginTests(view, key);
        try {
            sameCheckout(build.fingerprint());
            List<SpecRequirement> delivered = this.repositories.written(view).stream().filter(requirement ->
                    build.runs().stream().anyMatch(run -> run.repository().equals(requirement.repository()))).toList();
            this.repositories.markDelivered(view, delivered);
        }
        catch (RuntimeException failure) {
            this.repositories.takeBack(view, key);
            throw failure;
        }
    }

    void rollbackCandidates() {
        for (int round = this.wiring.limits().maxReviewRounds(); round >= 1; round--) {
            this.repositories.takeBack(this.board.view(), StepKey.of(AgentId.DEVELOPMENT_IMPLEMENT, round));
        }
    }

    private <T> @Nullable T call(AgentId agent, DeliveryBrief brief, Class<T> type, AttemptContext attempt) {
        screen(brief.render());
        RunBudget budget = RunBudget.of(this.wiring.limits().maxTokens()).spend(this.board.tokensSpent());
        return this.wiring.catalog().require(agent, DeliveryBrief.class, type).run(brief,
                new AgentSession(this.board.work(), budget, attempt, this.contexts));
    }

    private void sameCheckout(String expected) {
        if (expected.isBlank() || !this.repositories.deliveryFingerprint(this.board.view()).equals(expected)) {
            throw new StepFailureException(new StepFailure.Fatal(ReasonCode.SPEC_REFUSED,
                    "The checkout no longer matches the reviewed candidate"));
        }
    }

    private void screen(String text) {
        this.wiring.screen().inspect(text).filter(RunPass.SCREENED::contains).ifPresent(refused -> {
            throw new StepFailureException(new StepFailure.Fatal(refused, "the screen refused delivery evidence"));
        });
    }

    private static StepFailureException invalid(String detail) {
        return new StepFailureException(new StepFailure.Semantic(ReasonCode.SCHEMA_INVALID, detail));
    }
}
