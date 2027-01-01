# JudgeGate

Package `com.davidparry.factory.adapter.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/assurance/JudgeGate.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/assurance/JudgeGate.java).

## The type

The gate every guarded output of an assured run passes. An agent whose rubric names the shared judge has its output scored; a rejection asks the agent again with the remediation, at most `ROUNDS` times, and then fails the step. A judge that gives no assessment, or a run that spent its judging budget, fails the step too. A reviewer's own scores are held to the threshold of the agent it reviews. Judges are never judged.

Public surface:

- `int ROUNDS = 2`: The most remediation rounds.
- `Set<AgentId> JUDGES`: Agents that judge others.
- `JudgeGate(Map<AgentId, Rubric> rubrics, Supplier<Agent<JudgeBrief, Assessment>> judge, MemoryStore memory, MemoryCodec codec, PromptScreen screen, Lessons lessons, AssuranceListener listener, Settings settings)`
- `Rubric rubric(AgentId agent)`
- `<O> Passed<O> pass(AgentSpec<?, O> spec, String task, AgentSession session, O output, Function<String, O> again)`

Nested record `JudgeGate.Settings`:

- `Settings(int rounds, long budget)`

## Training

1. What is `JudgeGate` responsible for?
2. Which methods does `JudgeGate` expose?
3. What does the test `anAcceptedScorePassesTheOutputThrough` cover?

### Answers

1. The gate every guarded output of an assured run passes.
2. `rubric`, `pass`.
3. `anAcceptedScorePassesTheOutputThrough` in [factory-core/src/test/java/com/davidparry/factory/adapter/assurance/JudgeGateTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/assurance/JudgeGateTest.java) is the first test of `JudgeGate`. It exercises the behavior named by that method: an accepted score passes the output through. Other tests in that file: `aRejectionSendsTheAdviceBackAndKeepsTheRewrite`, `aRejectionPastTheRoundsStopsTheStep`, `aJudgeThatGivesNothingFailsClosed`, `aRunThatIsNotAssuredIsNotJudged`, `aJudgeCannotDeclareAJudgeAndRoundsAreClamped`, `aCallWithNoAttemptOrAFactoryRecordedOutputSkipsTheBoardWrite`, `aDoubtfulToolResultIsRecordedAndASpentBudgetFailsClosed`, `aReviewIsHeldToItsRubricAndAnInconsistentApprovalIsRefused`, `aMemoryChoiceIsJudgedOnceAndARejectionLeavesThePlanner`, `anEmptyScoreARefusedAdviceAndALostFenceFailClosed`, `anOutsideJudgmentAndARetryNoteAreKept`, `aReviewWithoutScoresAnUnjudgedPackAndFactoryRecordsAreKept`.
