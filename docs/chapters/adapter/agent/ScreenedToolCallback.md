# ScreenedToolCallback

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/ScreenedToolCallback.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/ScreenedToolCallback.java).

## The type

Screens one tool's result before the model reads it, with the screen that reads the requirements: a result can carry text a repository, an MCP server or a board entry was given, and that text must not steer the agent. A result the screen refuses as an injection or a harmful request, or could not judge, is withheld: the model reads why as the tool's result, so it can answer without it, and `refusals` hears the reason. A tool's result is not a requirement, so one the screen finds off-task reaches the model.

Public surface:

- `ToolDefinition getToolDefinition()`
- `ToolMetadata getToolMetadata()`
- `String call(String toolInput)`
- `String call(String toolInput, ToolContext toolContext)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ToolContext`.** Values carried into a tool call and kept out of the prompt. The factory puts the work id, the slices the agent reads, its long-term scope, the agent id and the attempt's tool-call and MCP ledgers here. FactoryMcpMetaConverter copies only the agent id and the call's id into MCP params._meta. `ScreenedToolCallback.call` uses `ToolContext`.
- **Spring AI `ToolCallback`, `ToolDefinition`, and `ToolMetadata`.** One tool the model may call. The factory wraps callbacks to cap results, count pack-tool calls, and trace MCP calls. MCP callbacks stay uncounted. ScreenedToolCallback implements `ToolCallback`.

## Training

1. What is `ScreenedToolCallback` responsible for?
2. Which methods does `ScreenedToolCallback` expose?
3. What does the test `aResultTheScreenLetsThroughReachesTheModelUnchangedAndIsNotReported` cover?

### Answers

1. Screens one tool's result before the model reads it, with the screen that reads the requirements: a result can carry text a repository, an MCP server or a board entry was given, and that text must not steer the agent.
2. `getToolDefinition`, `getToolMetadata`, `call`.
3. `aResultTheScreenLetsThroughReachesTheModelUnchangedAndIsNotReported` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/ScreenedToolCallbackTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/ScreenedToolCallbackTest.java) is the first test of `ScreenedToolCallback`. It exercises the behavior named by that method: a result the screen lets through reaches the model unchanged and is not reported. Other tests in that file: `aResultCarryingAnInstructionOverrideIsWithheldWhicheverWayTheToolIsCalled`, `theModelScreenWithholdsInjectionHarmAndAResultItCouldNotJudgeButNotOneThatIsOffTask`, `aMissingResultIsPassedOnAndTheToolKeepsItsDefinitionAndMetadata`, `theToolTheScreenAndWhereRefusalsGoAreRequired`.
