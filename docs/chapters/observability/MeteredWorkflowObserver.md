# MeteredWorkflowObserver

Package `com.davidparry.factory.observability`. Source: [factory-core/src/main/java/com/davidparry/factory/observability/MeteredWorkflowObserver.java](../../../factory-core/src/main/java/com/davidparry/factory/observability/MeteredWorkflowObserver.java).

## The type

Turns agent and run events into meters. The step tag is the agent id, which comes from the pack catalog and so stays bounded, or `run` for a guardrail that stopped the run; a run's step key, which carries the round, is never a tag.

Public surface:

- `MeteredWorkflowObserver(MeterRegistry registry)`
- `void guardrailViolated(AgentId agent, String model, ReasonCode rule)`
- `void outputCorrected(AgentId agent, String model, ReasonCode rule)`
- `void toolRefused(AgentId agent, String model, String tool, ReasonCode rule)`
- `void outputVerified(AgentId agent, String model, Object output)`: A readiness verdict is counted by its status; any other output is not a verdict.
- `void schemaRepaired(AgentId agent, int repairs)`
- `void contextPlanned(AgentId agent, String model, int tokens, String outcome)`
- `void modelRouted(AgentId agent, String model, String outcome)`
- `void mcpCalled(AgentId agent, String tool, String outcome)`
- `void mcpTimed(AgentId agent, String tool, String outcome, Duration took)`
- `void modelSpent(AgentId agent, String model, double usd)`
- `void modelTokens(AgentId agent, String model, PromptUsage prompt, long completionTokens)`
- `void stepAttempted(AgentId agent, String outcome)`
- `void runStatusChanged(RunStatus status)`
- `void guardrailViolated(ReasonCode rule)`
- `void clarificationRound()`
- `void screened(String outcome, Duration took)`
- `void humanRequested(AgentId agent, String kind, String rule)`
- `void humanDecided(String kind, String outcome, Duration waited)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. The `MeteredWorkflowObserver` constructor takes `MeterRegistry`.

## Training

1. What is `MeteredWorkflowObserver` responsible for?
2. Which methods does `MeteredWorkflowObserver` expose?
3. What does the test `contextBudgetAndTruncationAreGuardrailViolationsOfTheStepAndModel` cover?

### Answers

1. Turns agent and run events into meters.
2. `guardrailViolated`, `outputCorrected`, `toolRefused`, `outputVerified`, `schemaRepaired`, `contextPlanned`, `modelRouted`, `mcpCalled`, `mcpTimed`, `modelSpent`, `modelTokens`, `stepAttempted`, `runStatusChanged`, `clarificationRound`, `screened`, `humanRequested`, `humanDecided`.
3. `contextBudgetAndTruncationAreGuardrailViolationsOfTheStepAndModel` in [factory-core/src/test/java/com/davidparry/factory/observability/MeteredWorkflowObserverTest.java](../../../factory-core/src/test/java/com/davidparry/factory/observability/MeteredWorkflowObserverTest.java) is the first test of `MeteredWorkflowObserver`. It exercises the behavior named by that method: context budget and truncation are guardrail violations of the step and model. Other tests in that file: `aViolationOnACallWithoutAProfiledModelTagsTheModelAsNone`, `aCorrectedReplyIsAViolationOfItsRuleWithTheCorrectedOutcome`, `eachScreenIsTimedByItsOutcome`, `workflowAndModelLimitViolationsCarryTheSameTagKeys`, `aRefusedToolCallIsAViolationTaggedWithTheTool`, `schemaRepairsAreCountedOnlyWhenThereWereAny`, `contextTokensAreADistributionByStepModelAndOutcome`, `stepAttemptsAndRunStatusesAreCounted`, `eachVerifiedVerdictIsCountedByItsStatusAndNoOtherOutputIs`, `eachClarificationRoundIsCounted`, `eachModelsPartInACallIsCountedByStepModelAndOutcome`, `mcpCallsAreCountedByStepToolAndOutcome`, `aGuardrailThatStoppedTheRunIsCountedUnderTheRunApartFromTheRefusedReplies`, `mcpCallsThatReachedTheirServerAreTimedByStepToolAndOutcome`, `eachCallsCostIsAddedUpInDollarsByStepAndModel`, `eachCallsTokensAreAddedUpByTypeSoTheCacheHitRateCanBeRead`, `everyMeterItWritesPassesTheTagGuard`.
