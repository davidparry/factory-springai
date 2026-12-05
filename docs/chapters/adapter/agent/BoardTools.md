# BoardTools

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/BoardTools.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/BoardTools.java).

## The type

Read-only board access for an agent whose prompt left an entry out, modelled on Embabel's `BlackboardTools`. A pack opts in by listing the `board` tool.

Public surface:

- `ToolId ID = new ToolId("board")`
- `BoardTools(MemoryStore memory)`
- `String boardLast(String slice, ToolContext context)`
- `String boardGet(long sequence, ToolContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ToolContext`.** Values carried into a tool call and kept out of the prompt. The factory puts the work id, the slices the agent reads, its long-term scope, the agent id and the attempt's tool-call and MCP ledgers here. FactoryMcpMetaConverter copies only the agent id and the call's id into MCP params._meta. `BoardTools.boardLast` uses `ToolContext`.
- **Spring AI `@Tool` and `@ToolParam`.** Marks a Java method as a model tool and names its parameters. Board and memory-search tools are written this way. BoardTools uses `Tool` in this file.

## Training

1. What is `BoardTools` responsible for?
2. Which methods does `BoardTools` expose?
3. What does the test `boardLastReturnsTheNewestEntryOfAReadableSlice` cover?

### Answers

1. Read-only board access for an agent whose prompt left an entry out, modelled on Embabel's `BlackboardTools`.
2. `boardLast`, `boardGet`.
3. `boardLastReturnsTheNewestEntryOfAReadableSlice` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/BoardToolsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/BoardToolsTest.java) is the first test of `BoardTools`. It exercises the behavior named by that method: board last returns the newest entry of a readable slice. Other tests in that file: `boardGetReturnsANumberedEntryOfAReadableSlice`, `slicesThePackDoesNotReadStayOutOfReach`, `hiddenEntriesStayHidden`, `anotherWorksBoardIsNeverReached`, `aSliceNamedBadlyOrAContextThatReadsNoSliceReadsNothing`, `withoutAWorkInTheContextNothingIsRead`.
