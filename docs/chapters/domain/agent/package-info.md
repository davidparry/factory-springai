# package-info

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/package-info.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/package-info.java).

## The type

Task-specific agents and what runs them: packs and specs, sessions and budgets, the context planner that fits memory into a prompt, and the step runner that retries failed attempts. Policy lives in a pack directory under `classpath:agents/`; `Agent` is the connector that prepares input, draws memory, calls the model, parses, verifies and writes back.

Types in this package:

- [Agent](Agent.md)
- [AgentBinding](AgentBinding.md)
- [AgentCatalog](AgentCatalog.md)
- [AgentId](AgentId.md)
- [AgentObserver](AgentObserver.md)
- [AgentPack](AgentPack.md)
- [AgentSession](AgentSession.md)
- [AgentSpec](AgentSpec.md)
- [AskCondition](AskCondition.md)
- [AskKind](AskKind.md)
- [AskRule](AskRule.md)
- [AttemptContext](AttemptContext.md)
- [AttemptListener](AttemptListener.md)
- [AttemptReport](AttemptReport.md)
- [ContextCandidate](ContextCandidate.md)
- [ContextPlan](ContextPlan.md)
- [ContextPlanner](ContextPlanner.md)
- [ContextRequest](ContextRequest.md)
- [ContextSelection](ContextSelection.md)
- [FailureClassifier](FailureClassifier.md)
- [HumanOutcome](HumanOutcome.md)
- [HumanPage](HumanPage.md)
- [HumanRulebook](HumanRulebook.md)
- [HumanRules](HumanRules.md)
- [LlmOptions](LlmOptions.md)
- [LongTermCandidates](LongTermCandidates.md)
- [MemorySelectionRequest](MemorySelectionRequest.md)
- [MemorySelector](MemorySelector.md)
- [ModelRole](ModelRole.md)
- [OutputCheck](OutputCheck.md)
- [OutputGuard](OutputGuard.md)
- [PageValues](PageValues.md)
- [ReasonCode](ReasonCode.md)
- [RetryNotes](RetryNotes.md)
- [RetryPolicy](RetryPolicy.md)
- [RunBudget](RunBudget.md)
- [Skill](Skill.md)
- [SkillId](SkillId.md)
- [Sleeper](Sleeper.md)
- [StepAttempt](StepAttempt.md)
- [StepFailure](StepFailure.md)
- [StepFailureException](StepFailureException.md)
- [StepHistory](StepHistory.md)
- [StepKey](StepKey.md)
- [StepOptions](StepOptions.md)
- [StepOutcome](StepOutcome.md)
- [StepRunner](StepRunner.md)
- [ToolContract](ToolContract.md)
- [ToolId](ToolId.md)
- [TryLimit](TryLimit.md)

## Training

1. What is the package `com.davidparry.factory.domain.agent` for?
2. Which types does it hold?

### Answers

1. Task-specific agents and what runs them: packs and specs, sessions and budgets, the context planner that fits memory into a prompt, and the step runner that retries failed attempts.
2. `Agent`, `AgentBinding`, `AgentCatalog`, `AgentId`, `AgentObserver`, `AgentPack`, `AgentSession`, `AgentSpec`, `AskCondition`, `AskKind`, `AskRule`, `AttemptContext`, `AttemptListener`, `AttemptReport`, `ContextCandidate`, `ContextPlan`, `ContextPlanner`, `ContextRequest`, `ContextSelection`, `FailureClassifier`, `HumanOutcome`, `HumanPage`, `HumanRulebook`, `HumanRules`, `LlmOptions`, `LongTermCandidates`, `MemorySelectionRequest`, `MemorySelector`, `ModelRole`, `OutputCheck`, `OutputGuard`, `PageValues`, `ReasonCode`, `RetryNotes`, `RetryPolicy`, `RunBudget`, `Skill`, `SkillId`, `Sleeper`, `StepAttempt`, `StepFailure`, `StepFailureException`, `StepHistory`, `StepKey`, `StepOptions`, `StepOutcome`, `StepRunner`, `ToolContract`, `ToolId`, `TryLimit`.
