# OpenAiModels

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/OpenAiModels.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/OpenAiModels.java).

## The type

OpenAI models through Embabel's `OpenAiCompatibleModelFactory`; effort is the reasoning effort.

Public surface:

- `OpenAiModels(OpenAiCompatibleModelFactory factory)`
- `ModelProvider provider()`
- `LlmService<?> build(ModelSettings settings, PricingModel pricing)`
- `LlmOptions tune(LlmOptions options, ModelSettings settings)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. The `OpenAiModels` constructor takes `OpenAiCompatibleModelFactory`.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. `OpenAiModels.tune` uses `LlmOptions`.

## Training

1. What is `OpenAiModels` responsible for?
2. Which methods does `OpenAiModels` expose?
3. What does the test `effortBecomesTheReasoningEffort` cover?

### Answers

1. OpenAI models through Embabel's `OpenAiCompatibleModelFactory`; effort is the reasoning effort.
2. `provider`, `build`, `tune`.
3. `effortBecomesTheReasoningEffort` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/OpenAiModelsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/OpenAiModelsTest.java) is the first test of `OpenAiModels`. It exercises the behavior named by that method: effort becomes the reasoning effort. Other tests in that file: `withoutEffortTheOptionsAreUnchanged`.
