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

- **Embabel tools.** A Tool is something a model may call during a prompt: @LlmTool turns a method into one, and a DelegatingTool wraps another. A ToolCallContext carries values to a tool from outside the prompt; a run's carries its work id, so BoardTools reads that run's blackboard. CountedTool counts each call against the step's cap and cuts a long result, and a tool's exception goes back to the model as its result, except a ToolControlFlowSignal, which is Embabel's to handle. In `BoardTools`: `@LlmTool` on `boardLast`; `ToolCallContext` in `boardLast` and `process`.
- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `BoardTools`: `AgentPlatform` in `platform` and the constructor; `AgentProcess` in `boardLast` and `process`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. The `BoardTools` constructor takes `JsonMapper`.

## Training

1. What is `BoardTools` responsible for?
2. Which methods does `BoardTools` expose?
3. Which project types use `BoardTools`?
4. Which Embabel pieces does `BoardTools` use, and where?

### Answers

1. Read-only access to the calling run's blackboard, for an agent whose prompt left something out.
2. `boardLast`.
3. [FactoryTools](FactoryTools.md) and [RunConfig](../../config/RunConfig.md).
4. Embabel tools: `@LlmTool` on `boardLast`; `ToolCallContext` in `boardLast` and `process`. Embabel platform and processes: `AgentPlatform` in `platform` and the constructor; `AgentProcess` in `boardLast` and `process`.
