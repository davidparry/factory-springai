# AssuredImprovement

Package `com.davidparry.factory.adapter.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/assurance/AssuredImprovement.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/assurance/AssuredImprovement.java).

## The type

Holds the improvement workflow to the same judges as a run. A decision that proposes a change is scored by the shared judge, and an accepted draft is read by the Security Agent. Either refusal, or a judge that cannot answer, withholds the change. What triage found is kept as a finding.

Public surface:

- `AssuredImprovement(ImprovementWorkflow workflow, JudgeGate gate, Assurance assurance, Lessons lessons)`
- `Decision decide(LeasedPass pass, List<ReplayTurn> turns)`

## Training

1. What is `AssuredImprovement` responsible for?
2. Which methods does `AssuredImprovement` expose?
3. What does the test `aDecisionThatIsNotPublishableIsKeptAsAFinding` cover?

### Answers

1. Holds the improvement workflow to the same judges as a run.
2. `decide`.
3. `aDecisionThatIsNotPublishableIsKeptAsAFinding` in [factory-core/src/test/java/com/davidparry/factory/adapter/assurance/AssuredImprovementTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/assurance/AssuredImprovementTest.java) is the first test of `AssuredImprovement`. It exercises the behavior named by that method: a decision that is not publishable is kept as a finding. Other tests in that file: `aJudgeThatRejectsTheTriageWithholdsTheChange`, `aRejectedDraftIsJudgedAndThenLeftAsItWas`, `aCriticalSecurityFindingWithholdsAnAcceptedDraft`, `anAcceptedDraftThatClearsBothChecksIsKept`, `aJudgeThatCannotAnswerWithholdsTheChange`.
