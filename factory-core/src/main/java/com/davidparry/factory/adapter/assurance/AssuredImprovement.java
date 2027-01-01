package com.davidparry.factory.adapter.assurance;

import java.util.List;
import java.util.stream.Collectors;

import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.assurance.Judged;
import com.davidparry.factory.domain.assurance.SecurityBrief;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.LeasedPass;
import com.davidparry.factory.domain.improvement.ReplayTurn;

/**
 * Holds the improvement workflow to the same judges as a run. A decision that proposes a change is
 * scored by the shared judge, and an accepted draft is read by the Security Agent. Either refusal,
 * or a judge that cannot answer, withholds the change. What triage found is kept as a finding.
 */
public final class AssuredImprovement implements ImprovementWorkflow {

    private final ImprovementWorkflow workflow;

    private final JudgeGate gate;

    private final Assurance assurance;

    private final Lessons lessons;

    public AssuredImprovement(ImprovementWorkflow workflow, JudgeGate gate, Assurance assurance, Lessons lessons) {
        this.workflow = workflow;
        this.gate = gate;
        this.assurance = assurance;
        this.lessons = lessons;
    }

    @Override
    public Decision decide(LeasedPass pass, List<ReplayTurn> turns) {
        Decision decision = this.workflow.decide(pass, turns);
        Judgment judgment = decision.judgment();
        if (!judgment.changeKind().publishable()) {
            this.lessons.triaged(pass.work(), judgment);
            return decision;
        }
        AgentSession session = new AgentSession(pass.work());
        String triage = "agent: " + judgment.agent() + "\nverdict: " + judgment.verdict().code() + "\nchange: "
                + judgment.changeKind().code() + "\nsuggestion: " + judgment.suggestion();
        String draft = judgment.edits().stream().map(edit -> edit.path() + "\n" + edit.content())
                .collect(Collectors.joining("\n\n"));
        try {
            Judged judged = this.gate.outside(AgentId.IMPROVEMENT_TRIAGE, session,
                    "A pass ended " + pass.status() + ". " + pass.metrics() + "\n" + turns, triage);
            if (!judged.accepted()) {
                return withheld(judgment, "The judge rejected the triage: " + judged.assessment().advice());
            }
            this.lessons.triaged(pass.work(), judgment);
            if (!decision.accepted()) {
                return decision;
            }
            SecurityReport report = this.assurance.assess(session, new SecurityBrief(SecurityReport.IMPROVEMENT,
                    triage, List.of(), List.of(), draft));
            this.lessons.reviewed("factory", pass.work().value(), report);
            return report.blocked() ? withheld(judgment, "The security review blocked the change: "
                    + String.join("; ", report.blockers())) : decision;
        }
        catch (StepFailureException unavailable) {
            return withheld(judgment, "The change could not be checked: " + unavailable.failure().reason());
        }
    }

    private static Decision withheld(Judgment judgment, String why) {
        return new Decision(Judgment.instruction(judgment.agent(), judgment.verdict(),
                why + "\n" + judgment.suggestion()), false);
    }
}
