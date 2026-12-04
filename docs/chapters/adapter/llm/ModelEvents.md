# ModelEvents

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelEvents.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelEvents.java).

## The type

Learns from every model call Embabel makes: a call that failed because its model is down, rate limited, refusing the key or missing puts the model on cooldown, so the action's retry moves to the next model; a call that returned adds its tokens and cost to the spend budgets, under the agent the call ran for.

Public surface:

- `ModelEvents(ModelCooldowns cooldowns, SpendLedger spend, Function<Throwable, StepFailure> classifier, Set<String> agents)`
- `void onProcessEvent(AgentProcessEvent event)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel events.** What Embabel tells its AgenticEventListeners about each process, on the process's own thread: a process waiting, completing, failing or being stopped, an object added to or bound on its blackboard, an action starting and finishing, and each model call with its reply or failure. PassEvents sends the notices and archives a completed run, BoardEventPublisher sends board events, FactoryMeters counts the factory's meters, ModelEvents cools down a failing model and adds up a call's spend, and ReplayRecorder records a pass for the improvement loop. In `ModelEvents`: `AgentProcessEvent`, `LlmCallFailedEvent` and `LlmInvocationEvent` in `onProcessEvent`; `AgenticEventListener`, which `ModelEvents` implements.

## Training

1. What is `ModelEvents` responsible for?
2. Which methods does `ModelEvents` expose?
3. Which project types use `ModelEvents`?
4. Which Embabel pieces does `ModelEvents` use, and where?

### Answers

1. Learns from every model call Embabel makes: a call that failed because its model is down, rate limited, refusing the key or missing puts the model on cooldown, so the action's retry moves to the next model; a call that returned adds its tokens and cost to the spend budgets, under the agent the call ran for.
2. `onProcessEvent`.
3. [LlmConfig](../../config/LlmConfig.md).
4. Embabel events: `AgentProcessEvent`, `LlmCallFailedEvent` and `LlmInvocationEvent` in `onProcessEvent`; `AgenticEventListener`, which `ModelEvents` implements.
