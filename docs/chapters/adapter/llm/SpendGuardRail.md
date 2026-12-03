# SpendGuardRail

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/SpendGuardRail.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/SpendGuardRail.java).

## The type

Embabel's budget guardrail on one role's calls: it refuses a call, before it is sent, when the model the role would get has used up a spend budget. The role gets such a model only once every one of its models has used one up. Spend is counted after each call returns, so the call that crosses a limit is paid for and the one after it is refused.

Public surface:

- `String NAME = "SpendGuardRail"`: The name Embabel reports a refusal under.
- `SpendGuardRail(FactoryRoleResolver resolver, String role)`
- `String getName()`
- `String getDescription()`
- `ValidationResult validate(String input, Blackboard blackboard)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. SpendGuardRail implements `UserInputGuardRail`.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. `SpendGuardRail.validate` uses `ValidationResult`.

## Training

1. What is `SpendGuardRail` responsible for?
2. Which methods does `SpendGuardRail` expose?
3. Which project types use `SpendGuardRail`?

### Answers

1. Embabel's budget guardrail on one role's calls: it refuses a call, before it is sent, when the model the role would get has used up a spend budget.
2. `getName`, `getDescription`, `validate`.
3. [RoleStepModels](RoleStepModels.md).
