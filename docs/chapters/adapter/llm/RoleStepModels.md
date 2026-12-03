# RoleStepModels

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/RoleStepModels.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/RoleStepModels.java).

## The type

Sends each step to its agent's role, which `FactoryRoleResolver` answers, under the agent's id so its calls count against the agent's budgets. A call to a model that has used up a spend budget, which the role gets only when all of its models have, fails before it is sent, and so does a prompt larger than the chosen model's `max-prompt-tokens` or its Ollama window less its reply. Whether the role has a model left to try is the resolver's answer without its last resort.

Public surface:

- `RoleStepModels(FactoryRoleResolver resolver, TokenCountEstimator<String> estimator)`
- `PromptRunner prompt(OperationContext context, AgentPack pack)`
- `Optional<String> available(AgentPack pack)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `RoleStepModels.prompt` uses `OperationContext`.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. The `RoleStepModels` constructor takes `TokenCountEstimator`.

## Training

1. What is `RoleStepModels` responsible for?
2. Which methods does `RoleStepModels` expose?
3. Which project types use `RoleStepModels`?

### Answers

1. Sends each step to its agent's role, which `FactoryRoleResolver` answers, under the agent's id so its calls count against the agent's budgets.
2. `prompt`, `available`.
3. [LlmConfig](../../config/LlmConfig.md).
