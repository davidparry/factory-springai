# ScreenOverride

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/ScreenOverride.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/ScreenOverride.java).

## The type

Lets a named reviewer overrule the texts on one work that the `InputScreen` still refuses, then runs one pass. The allowance lives in this process, as the screen's verdict cache does. A run escalated by the screen starts over from its blackboard when those texts are allowed. Any other final status stays as it was recorded. Rewriting or deleting a memory context is what stops a stored answer from reaching a later run.

Public surface:

- `ScreenOverride(AgentPlatform platform, InputScreen screen, Supplier<DecisionService> decider, Runs runs)`: `decider` gives the decision service the screen asks outside a run's actions.
- `RunResult allow(WorkId work, String reviewer)`: Allows every requirements text, answer and decision note on `work` that the screen still refuses, then runs one pass.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. The `ScreenOverride` constructor takes `AgentPlatform`.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. The `ScreenOverride` constructor takes `DecisionService`.

## Training

1. What is `ScreenOverride` responsible for?
2. Which methods does `ScreenOverride` expose?
3. Which project types use `ScreenOverride`?

### Answers

1. Lets a named reviewer overrule the texts on one work that the `InputScreen` still refuses, then runs one pass.
2. `allow`.
3. [RunConfig](../../config/RunConfig.md) and [ScreenOverrideController](../../admin/ScreenOverrideController.md).
