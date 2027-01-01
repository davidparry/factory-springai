package com.davidparry.factory.domain.route;

import java.util.LinkedHashSet;
import java.util.List;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.assurance.SecurityProposal;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.delivery.DeliveryBrief;
import com.davidparry.factory.domain.delivery.DevelopmentDraft;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.run.RiskTier;
import com.davidparry.factory.domain.run.RunGovernance;
import com.davidparry.factory.domain.testing.ArchitectureReview;
import com.davidparry.factory.domain.testing.TestRun;

/** Where a review, a blocker or a security finding sends a run. */
public final class RouteRules {

    private RouteRules() {
    }

    /** What a closed review round leads to. */
    public enum Outcome {
        /** The run goes on. */
        PROCEED,
        /** Another round changes the work. */
        AGAIN,
        /** No round is left. */
        SPENT
    }

    /** The step a design review sends the run back to: the components when a finding is about one. */
    public static AgentId designSentTo(DesignReview review) {
        return review.components() ? AgentId.DESIGN_COMPONENTS : AgentId.DESIGN_TASK_PLAN;
    }

    /** The step a review of the tests sends the run back to: the scenarios when a finding is about one. */
    public static AgentId testSentTo(ArchitectureReview review) {
        return review.scenarios() ? AgentId.TESTS_SCENARIOS : AgentId.TESTS_UNIT;
    }

    /** The step a developer's blocker sends the run back to. */
    public static AgentId blockerSentTo(DevelopmentDraft.Blocker blocker) {
        return blocker.target() == DevelopmentDraft.Target.SCENARIO ? AgentId.TESTS_SCENARIOS : AgentId.TESTS_UNIT;
    }

    /**
     * What a review round leads to. A person may let a review stand; {@code blocked}, an open critical
     * security finding, is beyond anyone's approval.
     */
    public static Outcome outcome(boolean approved, boolean byPerson, boolean blocked, boolean last) {
        if (!blocked && (approved || byPerson)) {
            return Outcome.PROCEED;
        }
        return last ? Outcome.SPENT : Outcome.AGAIN;
    }

    /** Whether the RED evidence is complete enough to build on. */
    public static boolean deliverable(DeliveryBrief brief) {
        return !brief.redFingerprint().isBlank() && !brief.tests().runs().isEmpty() && brief.tests().runs().stream()
                .noneMatch(run -> !TestRun.FAILED.equals(run.status()) || !run.compiled()
                        || run.outcomes().stream().filter(TestRun.Outcome::failed).count()
                                != (long) run.failures() + run.errors());
    }

    /** Whether a person confirms the selected design. */
    public static boolean confirms(RunGovernance governance) {
        return governance.tier() == RiskTier.HIGH;
    }

    /** The security requirements every checkpoint set, each once, with critical proposals first. */
    public static List<String> required(List<SecurityReport> reports) {
        return required(reports, true);
    }

    /**
     * The security requirements every checkpoint set. Critical proposal requirements come first.
     * While {@code criticalAccepted} is false, later requirements wait and only those critical
     * proposals are listed.
     */
    public static List<String> required(List<SecurityReport> reports, boolean criticalAccepted) {
        LinkedHashSet<String> required = new LinkedHashSet<>();
        reports.stream().flatMap(report -> report.review().criticalProposals().stream())
                .map(SecurityProposal::requirement).filter(text -> !text.isEmpty()).forEach(required::add);
        if (!criticalAccepted) {
            return required.stream().limit(12).toList();
        }
        reports.stream().flatMap(report -> report.review().proposals().stream()).filter(proposal -> !proposal.critical())
                .map(SecurityProposal::requirement).filter(text -> !text.isEmpty()).forEach(required::add);
        reports.stream().flatMap(report -> report.review().requirements().stream()).forEach(required::add);
        return required.stream().limit(12).toList();
    }

    /** {@code story} followed by the security requirements later steps must meet and trace. */
    public static String secured(String story, List<String> required) {
        if (required.isEmpty()) {
            return story;
        }
        StringBuilder text = new StringBuilder(story)
                .append("\n\nSecurity requirements this change must meet. Account for each in your rationale or "
                + "description. They are constraints, so do not cite them as criterion ids:");
        for (int i = 0; i < required.size(); i++) {
            text.append("\n- Security requirement ").append(i + 1).append(": ").append(required.get(i));
        }
        return text.toString();
    }
}
