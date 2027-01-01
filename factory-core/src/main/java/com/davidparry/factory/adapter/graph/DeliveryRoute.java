package com.davidparry.factory.adapter.graph;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.delivery.DeliveryBrief;
import com.davidparry.factory.domain.delivery.DeliveryBuild;
import com.davidparry.factory.domain.delivery.DeliveryReview;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.delivery.DevelopmentDraft.Blocker;
import com.davidparry.factory.domain.run.RunBoard;
import com.davidparry.factory.domain.run.RunLimits;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.route.RouteRules;
import com.davidparry.factory.domain.testing.TestRun;

/** Deterministic redirects after the tests are approved; the models return findings, never node names. */
final class DeliveryRoute {

    static final String VERIFIED = "verified-delivery";
    static final String UNVERIFIED = "delivery-unverified";
    static final String ROUNDS = "delivery-rounds";

    private DeliveryRoute() {
    }

    static Next next(RunBoard board, RunLimits limits, long reviewed, DeliveryBrief brief) {
        List<String> notes = new ArrayList<>();
        for (int round = 1; round <= limits.maxReviewRounds(); round++) {
            StepKey developer = StepKey.of(AgentId.DEVELOPMENT_IMPLEMENT, round);
            if (usedBefore(board, developer, reviewed)) {
                continue;
            }
            if (!RouteRules.deliverable(brief)) {
                return Next.stop(FactoryRoute.ESCALATE, UNVERIFIED);
            }
            Optional<DevelopmentDraft> proposal = output(board, developer, DevelopmentDraft.class);
            if (proposal.isEmpty() || (proposal.get().evidence() == null && proposal.get().blocker() == null)) {
                notes.addAll(board.lastRerun(developer).stream().map(decision -> decision.note()).toList());
                return Next.step(AgentId.DEVELOPMENT_IMPLEMENT, round, brief.with(List.of(), brief.project(), notes),
                        DevelopmentDraft.class);
            }
            if (proposal.get().blocker() != null) {
                Blocker blocked = proposal.get().blocker();
                return blocked.target() == DevelopmentDraft.Target.REQUIREMENT
                        ? Next.stop(FactoryRoute.ESCALATE, "requirements-blocked") : new Next(null, blocked);
            }
            var evidence = proposal.get().evidence();
            DeliveryBrief candidate = new DeliveryBrief(brief.story(), brief.design(), brief.scenarios(), brief.tests(),
                    List.of(), brief.project(), List.copyOf(notes), brief.redFingerprint(), evidence, null);
            Optional<DeliveryBuild> build = output(board, StepKey.of(AgentId.BUILD_CHECK, round), DeliveryBuild.class);
            if (build.isEmpty()) {
                return Next.step(AgentId.BUILD_CHECK, round, candidate, DeliveryBuild.class);
            }
            switch (build.get().status()) {
                case UNVERIFIED:
                    return Next.stop(FactoryRoute.ESCALATE, UNVERIFIED);
                case REVISE:
                    notes.add("Build/check found: " + String.join("; ", build.get().problems()));
                    continue;
                case GREEN:
                    break;
            }
            if (AssuredRoute.on(board)) {
                Optional<FactoryRoute.Route> code = AssuredRoute.gate(board, SecurityReport.CODE, round,
                        "The change proposed:\n" + evidence + "\n\nThe build:\n" + build.get());
                if (code.isPresent()) {
                    return new Next(code.get(), null);
                }
            }
            Optional<DeliveryReview> judged = output(board, StepKey.of(AgentId.DEVELOPMENT_VALIDATE, round),
                    DeliveryReview.class);
            if (judged.isEmpty()) {
                return Next.step(AgentId.DEVELOPMENT_VALIDATE, round, candidate, DeliveryReview.class);
            }
            if (!judged.get().approved()) {
                notes.add("The implementation judge found: " + judged.get().findings());
                continue;
            }
            Optional<DeliveryReview> finalReview = output(board, StepKey.of(AgentId.ARCHITECTURE_DELIVERY_REVIEW, round),
                    DeliveryReview.class);
            if (finalReview.isEmpty()) {
                return Next.step(AgentId.ARCHITECTURE_DELIVERY_REVIEW, round,
                        new DeliveryBrief(brief.story(), brief.design(), brief.scenarios(), brief.tests(), List.of(),
                                brief.project(), List.copyOf(notes), brief.redFingerprint(), evidence, build.get()),
                        DeliveryReview.class);
            }
            if (finalReview.get().approved()) {
                return new Next(AssuredRoute.accept(board, VERIFIED, "The delivery review approved the change."),
                        null);
            }
            notes.add("The delivery architect found: " + finalReview.get().findings());
        }
        return Next.stop(FactoryRoute.ROUNDS_EXHAUSTED, ROUNDS);
    }

    /** A development round belongs to the reviewed test round it followed, even if a person reopened it. */
    private static boolean usedBefore(RunBoard board, StepKey developer, long reviewed) {
        return board.attempts(developer).stream().anyMatch(attempt -> attempt.entry().sequence() < reviewed);
    }

    static Optional<Blocker> testFeedback(RunBoard board, int round) {
        return board.succeeded(StepKey.of(AgentId.ARCHITECTURE_REVIEW, round))
                .flatMap(review -> board.attempts().stream()
                        .filter(attempt -> attempt.entry().sequence() > review.entry().sequence()
                                && AgentId.DEVELOPMENT_IMPLEMENT.value().equals(attempt.attempt().agent())
                                && attempt.attempt().succeeded())
                        .map(attempt -> board.output(attempt, DevelopmentDraft.class).blocker())
                        .filter(blocker -> blocker != null && blocker.target() != DevelopmentDraft.Target.REQUIREMENT)
                        .findFirst());
    }

    static <T> Optional<T> output(RunBoard board, StepKey key, Class<T> type) {
        return board.succeeded(key).map(attempt -> board.output(attempt, type));
    }

    record Next(FactoryRoute.@Nullable Route route, @Nullable Blocker testBlocker) {

        static Next stop(String node, String reason) {
            return new Next(FactoryRoute.Route.to(node, reason), null);
        }

        static <T> Next step(AgentId id, int round, DeliveryBrief brief, Class<T> output) {
            return new Next(new FactoryRoute.Step<>(StepKey.of(id, round), id, brief, DeliveryBrief.class, output)
                    .route(), null);
        }
    }
}
