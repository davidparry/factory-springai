# MemorySearchTools

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/MemorySearchTools.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/MemorySearchTools.java).

## The type

Long-term memory search for an agent whose pack sets `long-term.search-tool`, the second of DICE's two read tiers. The scope, meaning the run's contexts and the pack's types and confidence floor, comes from the tool context the agent sets, so the model can only narrow it with the words it searches for. Results pass through the tool-result cap like any other tool's.

Public surface:

- `ToolId ID = new ToolId("memory")`
- `MemorySearchTools(LongTermMemory memory)`
- `String memorySearch(String text, ToolContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ToolContext`.** Values carried into a tool call and kept out of the prompt. The factory puts the work id, the slices the agent reads, its long-term scope, the agent id and the attempt's tool-call and MCP ledgers here. FactoryMcpMetaConverter copies only the agent id and the call's id into MCP params._meta. `MemorySearchTools.memorySearch` uses `ToolContext`.
- **Spring AI `@Tool` and `@ToolParam`.** Marks a Java method as a model tool and names its parameters. Board and memory-search tools are written this way. MemorySearchTools uses `Tool` in this file.

## Training

1. What is `MemorySearchTools` responsible for?
2. Which methods does `MemorySearchTools` expose?
3. What does the test `theSearchToolIsScopedToTheRunsContextsAndThePacksTypes` cover?

### Answers

1. Long-term memory search for an agent whose pack sets `long-term.search-tool`, the second of DICE's two read tiers.
2. `memorySearch`.
3. `theSearchToolIsScopedToTheRunsContextsAndThePacksTypes` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/ChatClientAgentLongTermTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/ChatClientAgentLongTermTest.java): `MemorySearchTools` searches only the agent's long-term knowledge types, so a search for retention returns the procedural answer and not the episodic verdict.
