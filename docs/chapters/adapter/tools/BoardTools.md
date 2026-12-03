# BoardTools

Package `com.davidparry.factory.adapter.tools`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/tools/BoardTools.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/tools/BoardTools.java).

## The type

Read-only access to the calling run's blackboard, for an agent whose prompt left something out. A pack opts in by listing the `board` tool. The run is the one the call's tool context names, objects a run has hidden stay hidden, and results are cut like any other tool's.

Public surface:

- `String ID = "board"`
- `String WORK = "factory.work"`
- `BoardTools(AgentPlatform platform, JsonMapper json)`
- `String boardLast(String kind, ToolCallContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. The `BoardTools` constructor takes `AgentPlatform`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. The `BoardTools` constructor takes `JsonMapper`.

## Training

1. What is `BoardTools` responsible for?
2. Which methods does `BoardTools` expose?
3. Which project types use `BoardTools`?

### Answers

1. Read-only access to the calling run's blackboard, for an agent whose prompt left something out.
2. `boardLast`.
3. [FactoryTools](FactoryTools.md) and [RunConfig](../../config/RunConfig.md).
