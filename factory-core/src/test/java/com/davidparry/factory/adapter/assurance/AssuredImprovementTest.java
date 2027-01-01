package com.davidparry.factory.adapter.assurance;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.davidparry.factory.adapter.memory.InMemoryMemoryStore;
import com.davidparry.factory.domain.agent.Agent;
import com.davidparry.factory.domain.agent.AgentId;
import com.davidparry.factory.domain.agent.AgentSession;
import com.davidparry.factory.domain.agent.ReasonCode;
import com.davidparry.factory.domain.agent.StepFailure;
import com.davidparry.factory.domain.agent.StepFailureException;
import com.davidparry.factory.domain.assurance.Assessment;
import com.davidparry.factory.domain.assurance.JudgeBrief;
import com.davidparry.factory.domain.assurance.Rubric;
import com.davidparry.factory.domain.assurance.SecurityFinding;
import com.davidparry.factory.domain.assurance.SecurityReport;
import com.davidparry.factory.domain.assurance.SecurityReview;
import com.davidparry.factory.domain.improvement.ChangeKind;
import com.davidparry.factory.domain.improvement.FileEdit;
import com.davidparry.factory.domain.improvement.ImprovementWorkflow;
import com.davidparry.factory.domain.improvement.Judgment;
import com.davidparry.factory.domain.improvement.LeasedPass;
import com.davidparry.factory.domain.improvement.FindingStore;
import com.davidparry.factory.domain.improvement.Verdict;
import com.davidparry.factory.domain.memory.MemoryStore;
import com.davidparry.factory.domain.memory.WorkId;
import com.davidparry.factory.domain.run.PromptScreen;
import com.davidparry.factory.domain.run.RunStatus;
import com.davidparry.factory.testsupport.JsonFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class AssuredImprovementTest {

    private static final LeasedPass PASS = new LeasedPass(UUID.randomUUID(), new WorkId("billing"), RunStatus.FAILED,
            "status: failed");

    private final MemoryStore memory = new InMemoryMemoryStore(Clock.systemUTC());

    private final FindingStore store = new FindingStore(this.memory, JsonFixtures.codec());

    private final Lessons lessons = new Lessons(this.store);

    @Test
    void aDecisionThatIsNotPublishableIsKeptAsAFinding() {
        Judgment judgment = Judgment.instruction("readiness", Verdict.MISSED, "ask one question");
        AssuredImprovement assured = assured((pass, turns) -> new ImprovementWorkflow.Decision(judgment, true),
                score(90), clear());

        ImprovementWorkflow.Decision decision = assured.decide(PASS, List.of());

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment()).isEqualTo(judgment);
        assertThat(this.store.all()).isNotEmpty();
    }

    @Test
    void aJudgeThatRejectsTheTriageWithholdsTheChange() {
        AssuredImprovement assured = assured((pass, turns) -> publishable(true), score(40), clear());

        ImprovementWorkflow.Decision decision = assured.decide(PASS, List.of());

        assertThat(decision.accepted()).isFalse();
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.INSTRUCTION);
        assertThat(decision.judgment().suggestion()).contains("The judge rejected the triage");
    }

    @Test
    void aRejectedDraftIsJudgedAndThenLeftAsItWas() {
        AssuredImprovement assured = assured((pass, turns) -> publishable(false), score(90), clear());

        ImprovementWorkflow.Decision decision = assured.decide(PASS, List.of());

        assertThat(decision.accepted()).isFalse();
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.PACK);
    }

    @Test
    void aCriticalSecurityFindingWithholdsAnAcceptedDraft() {
        AssuredImprovement assured = assured((pass, turns) -> publishable(true), score(90), critical());

        ImprovementWorkflow.Decision decision = assured.decide(PASS, List.of());

        assertThat(decision.accepted()).isFalse();
        assertThat(decision.judgment().suggestion()).contains("The security review blocked the change");
    }

    @Test
    void anAcceptedDraftThatClearsBothChecksIsKept() {
        AssuredImprovement assured = assured((pass, turns) -> publishable(true), score(90), clear());

        ImprovementWorkflow.Decision decision = assured.decide(PASS, List.of());

        assertThat(decision.accepted()).isTrue();
        assertThat(decision.judgment().changeKind()).isEqualTo(ChangeKind.PACK);
    }

    @Test
    void aJudgeThatCannotAnswerWithholdsTheChange() {
        JudgeGate gate = new JudgeGate(java.util.Map.of(AgentId.IMPROVEMENT_TRIAGE,
                new Rubric("quality.judge", 70, List.of("fits"))), () -> {
                    throw new StepFailureException(new StepFailure.Fatal(ReasonCode.JUDGE_UNAVAILABLE, "down"));
                }, this.memory, JsonFixtures.codec(), new PromptScreen(), this.lessons, AssuranceListener.NONE,
                new JudgeGate.Settings(2, 40000));
        AssuredImprovement assured = new AssuredImprovement((pass, turns) -> publishable(true), gate,
                Assurance.returning((checkpoint, evidence) -> SecurityReport.of(checkpoint, clear())), this.lessons);

        ImprovementWorkflow.Decision decision = assured.decide(PASS, List.of());

        assertThat(decision.accepted()).isFalse();
        assertThat(decision.judgment().suggestion()).contains("The change could not be checked");
    }

    private AssuredImprovement assured(ImprovementWorkflow workflow, Assessment assessment, SecurityReview review) {
        Agent<JudgeBrief, Assessment> judge = new Agent<>() {
            @Override
            public AgentId id() {
                return AgentId.QUALITY_JUDGE;
            }

            @Override
            public Class<JudgeBrief> inputType() {
                return JudgeBrief.class;
            }

            @Override
            public Class<Assessment> outputType() {
                return Assessment.class;
            }

            @Override
            public Assessment run(JudgeBrief input, AgentSession session) {
                return assessment;
            }
        };
        JudgeGate gate = new JudgeGate(java.util.Map.of(AgentId.IMPROVEMENT_TRIAGE,
                new Rubric("quality.judge", 70, List.of("fits"))), () -> judge, this.memory, JsonFixtures.codec(),
                new PromptScreen(), this.lessons, AssuranceListener.NONE, new JudgeGate.Settings(2, 40000));
        Assurance assurance = new Assurance(null, null, new PromptScreen(), this.lessons, AssuranceListener.NONE, null,
                "") {
            @Override
            SecurityReport assess(AgentSession session, com.davidparry.factory.domain.assurance.SecurityBrief brief) {
                return SecurityReport.of(brief.checkpoint(), review);
            }
        };
        return new AssuredImprovement(workflow, gate, assurance, this.lessons);
    }

    private static ImprovementWorkflow.Decision publishable(boolean accepted) {
        return new ImprovementWorkflow.Decision(new Judgment("design.components", Verdict.MISSED, ChangeKind.PACK,
                "name one default", List.of(new FileEdit("agents/design-components/system.md", "Assume one default.")),
                null), accepted);
    }

    private static Assessment score(int value) {
        return new Assessment(List.of(new Assessment.Score("fits", value, "seen")), 70, 0.9, List.of(), List.of());
    }

    private static SecurityReview clear() {
        return new SecurityReview("clear", 0.9, List.of(), List.of(), List.of());
    }

    private static SecurityReview critical() {
        return new SecurityReview("exposed", 0.9, List.of(new SecurityFinding("data", "critical", "logged", "card",
                "drop it", "")), List.of(), List.of());
    }
}
