package com.davidparry.factory.adapter.graph;

import java.util.List;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.AttemptContext;
import com.davidparry.factory.domain.agent.RunBudget;
import com.davidparry.factory.domain.assurance.OptionBrief;
import com.davidparry.factory.domain.assurance.OptionScores;
import com.davidparry.factory.domain.assurance.SecurityEvidence;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.SecurityReview;
import com.davidparry.factory.domain.assurance.Selection;
import com.davidparry.factory.domain.design.ComponentDraft;
import com.davidparry.factory.domain.memory.ContextId;
import com.davidparry.factory.domain.route.RouteRules;
import com.davidparry.factory.domain.run.RunBoard;

/** The steps only an assured run takes: a security checkpoint, and the selection among design options. */
final class AssuranceSteps {

    private final GraphRunDriver.Wiring wiring;

    private final RunBoard board;

    private final List<ContextId> contexts;

    AssuranceSteps(GraphRunDriver.Wiring wiring, RunBoard board, List<ContextId> contexts) {
        this.wiring = wiring;
        this.board = board;
        this.contexts = contexts;
    }

    static boolean runs(AgentId id) {
        return AgentId.SECURITY_REVIEW.equals(id) || AgentId.ARCHITECTURE_SELECT.equals(id);
    }

    Object attempt(FactoryRoute.Step<?, ?> step, AttemptContext attempt) {
        RunBudget budget = RunBudget.of(this.wiring.limits().maxTokens()).spend(this.board.tokensSpent());
        AgentSession session = new AgentSession(this.board.work(), budget, attempt, this.contexts);
        Object output = step.input() instanceof AssuredRoute.Checkpoint checkpoint ? review(checkpoint, session)
                : select((OptionBrief) step.input(), session);
        this.board.replaceSuccess(attempt, step.agent(), output);
        return output;
    }

    /** The baseline and the acceptance read the repository itself; the others read the work under review. */
    private SecurityReport review(AssuredRoute.Checkpoint checkpoint, AgentSession session) {
        boolean reads = SecurityReport.BASELINE.equals(checkpoint.name())
                || SecurityReport.ACCEPTANCE.equals(checkpoint.name());
        SecurityEvidence evidence = reads ? this.wiring.repositories().securityEvidence(this.board.view())
                : SecurityEvidence.NONE;
        return this.wiring.assurance().review(this.board, session, checkpoint.name(), evidence,
                AssuredRoute.required(this.board), checkpoint.subject());
    }

    private Selection select(OptionBrief brief, AgentSession session) {
        OptionScores scores = this.wiring.catalog()
                .require(AgentId.ARCHITECTURE_SELECT, OptionBrief.class, OptionScores.class).run(brief, session);
        ComponentDraft draft = DeliveryRoute.output(this.board,
                com.davidparry.factory.domain.agent.StepKey.of(AgentId.DESIGN_COMPONENTS, 1), ComponentDraft.class)
                .orElseThrow();
        SecurityReview review = AssuredRoute.report(this.board, SecurityReport.ALTERNATIVES, 1).orElseThrow()
                .review();
        return Selection.of(draft.options().stream().map(ComponentDraft.Alternative::id).toList(),
                OptionNames.aligned(draft, scores), OptionNames.aligned(draft, review),
                this.board.governance().filter(RouteRules::confirms).isPresent());
    }
}
