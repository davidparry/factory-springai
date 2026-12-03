# PassSteps

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/PassSteps.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/PassSteps.java).

## The type

What each stage of a run does. The screen reads every text a person or a context put on the blackboard; the readiness agent judges the requirements round by round; the design agents run in order, each on what the one before wrote.

Public surface:

- `PassSteps(AgentPacks packs, InputScreen screen, PassSettings settings, PassLimits limits, HumanRequests requests, StepModels models, StepMemory memory, StepTools tools, JsonMapper json, Clock clock, PassListener listener)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. PassSteps uses `OperationContext` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. The `PassSteps` constructor takes `JsonMapper`.

## Training

1. What is `PassSteps` responsible for?
2. Where does `PassSteps` live?
3. Which project types use `PassSteps`?

### Answers

1. What each stage of a run does.
2. `factory-core/src/main/java/com/davidparry/factory/adapter/pass/PassSteps.java`.
3. [FactoryPass](FactoryPass.md), [RunConfig](../../config/RunConfig.md), [ScreenOverride](ScreenOverride.md) and [Stage](Stage.md).
