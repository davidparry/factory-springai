package com.davidparry.factory.adapter.graph;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.davidparry.factory.adapter.assurance.AssuranceBoard;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.StepKey;
import com.davidparry.factory.domain.assurance.OptionBrief;
import com.davidparry.factory.domain.assurance.SecurityFinding;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.Selection;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.design.DesignReview;
import com.davidparry.factory.domain.route.RouteRules;
import com.davidparry.factory.domain.run.RecordedAttempt;
import com.davidparry.factory.domain.run.RunBoard;

/** The checkpoints an assured run adds to {@link FactoryRoute}, read from its board alone. */
final class AssuredRoute {

    static final String BLOCKED = "security-blocked";

    static final String NO_OPTION = "no-acceptable-option";

    static final String CONFIRM = "selection-unconfirmed";

    /** Why a run waits for a person to accept a critical security proposal. */
    static final String PROPOSAL = "security-proposal";

    /** What the components agent is asked on the first round. */
    static final String ASK_OPTIONS = "Propose up to two other ways to divide this work under `alternatives`, each "
            + "with a short id of its own, its components and its rationale. Your top-level components are the "
            + "option `primary`. Every option must cover every criterion.";

    private AssuredRoute() {
    }

    /** One security checkpoint and the work it reads. */
    record Checkpoint(String name, String subject) {
    }

    static boolean on(RunBoard board) {
        return AssuranceBoard.assured(board.view());
    }

    static StepKey key(String checkpoint, int round) {
        return StepKey.of(new AgentId(AgentId.SECURITY_REVIEW.value() + "." + checkpoint), round);
    }

    static FactoryRoute.Route checkpoint(String name, int round, String subject) {
        return new FactoryRoute.Step<>(key(name, round), AgentId.SECURITY_REVIEW, new Checkpoint(name, subject),
                Checkpoint.class, SecurityReport.class).route();
    }

    static Optional<SecurityReport> report(RunBoard board, String name, int round) {
        return board.succeeded(key(name, round)).map(attempt -> AssuranceBoard.report(board, attempt));
    }

    /**
     * The checkpoint to run, the wait a critical proposal calls for, or the stop an unfixed critical
     * finding calls for; empty once it passed.
     */
    static Optional<FactoryRoute.Route> gate(RunBoard board, String name, int round, String subject) {
        Optional<SecurityReport> report = report(board, name, round);
        if (report.isEmpty()) {
            return Optional.of(checkpoint(name, round, subject));
        }
        SecurityReport held = report.get();
        if (!held.blocked()) {
            return Optional.empty();
        }
        if (repeated(board, name, round, held) || held.review().criticalProposals().isEmpty()) {
            return Optional.of(FactoryRoute.Route.to(FactoryRoute.ESCALATE, BLOCKED));
        }
        RecordedAttempt attempt = board.succeeded(key(name, round)).orElseThrow();
        if (AssuranceBoard.autoApprove(board.view()) || FactoryRoute.approved(board, attempt)) {
            return Optional.empty();
        }
        return Optional.of(FactoryRoute.Route.to(FactoryRoute.AWAIT_PERSON, PROPOSAL));
    }

    /** Completes the run once the acceptance checkpoint passed. */
    static FactoryRoute.Route accept(RunBoard board, String reason, String subject) {
        if (!on(board)) {
            return FactoryRoute.Route.to(FactoryRoute.COMPLETE, reason);
        }
        return gate(board, SecurityReport.ACCEPTANCE, 1, subject)
                .orElseGet(() -> FactoryRoute.Route.to(FactoryRoute.COMPLETE, reason));
    }

    /** The security requirements set so far by the checkpoints that still stand. */
    static List<String> required(RunBoard board) {
        List<SecurityReport> reports = reports(board);
        boolean waiting = !AssuranceBoard.autoApprove(board.view()) && !proposalApproved(board)
                && reports.stream().anyMatch(report -> !report.review().criticalProposals().isEmpty());
        return RouteRules.required(reports, !waiting);
    }

    /** The success a person is asked to accept a critical proposal of, when the route waits for one. */
    static Optional<RecordedAttempt> pendingProposal(RunBoard board) {
        return successes(board)
                .filter(attempt -> {
                    SecurityReport report = AssuranceBoard.report(board, attempt);
                    return report.blocked() && !report.review().criticalProposals().isEmpty()
                            && !FactoryRoute.approved(board, attempt);
                })
                .reduce((older, newer) -> newer);
    }

    /** The comparison of the first draft's options, until one is selected and, where needed, confirmed. */
    static Optional<FactoryRoute.Route> selection(RunBoard board, String story, ComponentDraft draft) {
        String compared = draft.compared(story);
        Optional<FactoryRoute.Route> held = gate(board, SecurityReport.ALTERNATIVES, 1, compared);
        if (held.isPresent()) {
            return held;
        }
        var chosen = board.succeeded(StepKey.of(AgentId.ARCHITECTURE_SELECT, 1));
        if (chosen.isEmpty()) {
            return Optional.of(new FactoryRoute.Step<>(StepKey.of(AgentId.ARCHITECTURE_SELECT, 1),
                    AgentId.ARCHITECTURE_SELECT, new OptionBrief(compared), OptionBrief.class, Selection.class)
                    .route());
        }
        Selection selection = board.output(chosen.get(), Selection.class);
        if (selection.none()) {
            return Optional.of(FactoryRoute.Route.to(FactoryRoute.ESCALATE, NO_OPTION));
        }
        if (selection.confirm() && !FactoryRoute.approved(board, chosen.get())) {
            return Optional.of(FactoryRoute.Route.to(FactoryRoute.ESCALATE, CONFIRM));
        }
        return Optional.empty();
    }

    /** The draft later steps build on: the selected option of the first round's draft. */
    static ComponentDraft chosen(RunBoard board, ComponentDraft draft) {
        return draft.chosen(DeliveryRoute.output(board, StepKey.of(AgentId.ARCHITECTURE_SELECT, 1), Selection.class)
                .map(Selection::chosen).orElse(""));
    }

    /** The design review with a critical security finding added as a component finding, so the design changes. */
    static DesignReview joined(DesignReview review, SecurityReport security, ComponentDraft draft) {
        if (!security.blocked()) {
            return review;
        }
        List<DesignReview.Finding> findings = new ArrayList<>(review.findings());
        ComponentDraft.Component first = draft.components().getFirst();
        findings.add(new DesignReview.Finding(DesignReview.COMPONENT, first.id(),
                first.requirementIds().stream().findFirst().orElse(""), "unmet-security",
                String.join("; ", security.blockers()), "Remove the critical security finding."));
        return new DesignReview(DesignReview.REVISE, findings, review.last(), review.assessment());
    }

    private static List<SecurityReport> reports(RunBoard board) {
        List<SecurityReport> reports = new ArrayList<>();
        board.attempts().stream().filter(attempt -> AgentId.SECURITY_REVIEW.value().equals(attempt.attempt().agent()))
                .map(attempt -> new StepKey(attempt.attempt().step())).distinct()
                .forEach(key -> board.succeeded(key).map(attempt -> AssuranceBoard.report(board, attempt))
                        .ifPresent(reports::add));
        return reports;
    }

    private static boolean proposalApproved(RunBoard board) {
        return successes(board).anyMatch(attempt -> FactoryRoute.approved(board, attempt));
    }

    /** Whether an earlier checkpoint already held the run on the same critical finding. */
    private static boolean repeated(RunBoard board, String name, int round, SecurityReport held) {
        Set<String> titles = held.review().about("").stream().filter(SecurityFinding::critical)
                .map(SecurityFinding::title).collect(Collectors.toSet());
        if (titles.isEmpty()) {
            return false;
        }
        StepKey current = key(name, round);
        return successes(board)
                .filter(attempt -> !new StepKey(attempt.attempt().step()).equals(current))
                .map(attempt -> AssuranceBoard.report(board, attempt))
                .filter(SecurityReport::blocked)
                .flatMap(report -> report.review().about("").stream())
                .filter(SecurityFinding::critical)
                .map(SecurityFinding::title)
                .anyMatch(titles::contains);
    }

    private static java.util.stream.Stream<RecordedAttempt> successes(RunBoard board) {
        return board.attempts().stream()
                .filter(attempt -> AgentId.SECURITY_REVIEW.value().equals(attempt.attempt().agent())
                        && attempt.attempt().succeeded())
                .map(attempt -> new StepKey(attempt.attempt().step())).distinct()
                .map(board::succeeded).flatMap(Optional::stream);
    }
}
