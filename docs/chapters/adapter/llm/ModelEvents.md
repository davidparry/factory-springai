# ModelEvents

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelEvents.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelEvents.java).

## The type

Learns from every model call Embabel makes: a call that failed because its model is down, rate limited, refusing the key or missing puts the model on cooldown, so the action's retry moves to the next model; a call that returned adds its tokens and cost to the spend budgets, under the agent the call ran for.

Public surface:

- `ModelEvents(ModelCooldowns cooldowns, SpendLedger spend, Function<Throwable, StepFailure> classifier, Set<String> agents)`
- `void onProcessEvent(AgentProcessEvent event)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. ModelEvents implements `AgenticEventListener`.

## Training

1. What is `ModelEvents` responsible for?
2. Which methods does `ModelEvents` expose?
3. Which project types use `ModelEvents`?

### Answers

1. Learns from every model call Embabel makes: a call that failed because its model is down, rate limited, refusing the key or missing puts the model on cooldown, so the action's retry moves to the next model; a call that returned adds its tokens and cost to the spend budgets, under the agent the call ran for.
2. `onProcessEvent`.
3. [LlmConfig](../../config/LlmConfig.md).
