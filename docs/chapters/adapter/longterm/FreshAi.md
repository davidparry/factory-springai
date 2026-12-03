# FreshAi

Package `com.davidparry.factory.adapter.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/longterm/FreshAi.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/longterm/FreshAi.java).

## The type

Embabel's `Ai`, taken afresh for every call. Each `Ai` Spring hands out runs its calls in a process of its own, which keeps every call it makes; a DICE component that lives as long as the application would otherwise hold one process's calls forever.

Public surface:

- `FreshAi(Supplier<Ai> ais)`
- `EmbeddingService withEmbeddingService(ModelSelectionCriteria criteria)`
- `PromptRunner withLlm(LlmOptions llm)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. FreshAi implements `Ai`.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. `FreshAi.withEmbeddingService` uses `EmbeddingService`.

## Training

1. What is `FreshAi` responsible for?
2. Which methods does `FreshAi` expose?
3. Which project types use `FreshAi`?

### Answers

1. Embabel's `Ai`, taken afresh for every call.
2. `withEmbeddingService`, `withLlm`.
3. [LongTermConfig](../../config/LongTermConfig.md).
