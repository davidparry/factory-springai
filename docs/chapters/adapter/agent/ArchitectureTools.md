# ArchitectureTools

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/ArchitectureTools.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/ArchitectureTools.java).

## The type

One area of a repository the survey indexed. A pack opts in by listing `architecture-area`. The result is the stored brief when that area's files are unchanged, and a fresh excerpt when they are not. The excerpt is capped so a monolith is read one area at a time.

Public surface:

- `ToolId ID = new ToolId("architecture-area")`
- `ArchitectureTools(CheckoutSessions checkouts, MemoryStore memory, MemoryCodec codec)`
- `String architecture_area(String url, String areaId, ToolContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ToolContext`.** Values carried into a tool call and kept out of the prompt. The factory puts the work id, the slices the agent reads, its long-term scope, the agent id and the attempt's tool-call and MCP ledgers here. FactoryMcpMetaConverter copies only the agent id and the call's id into MCP params._meta. `ArchitectureTools.architecture_area` uses `ToolContext`.
- **Spring AI `@Tool` and `@ToolParam`.** Marks a Java method as a model tool and names its parameters. Board and memory-search tools are written this way. ArchitectureTools uses `Tool` in this file.

## Training

1. What is `ArchitectureTools` responsible for?
2. Which methods does `ArchitectureTools` expose?
3. What does the test `theToolReadsOneAreaOfTheCheckoutAndRefusesACallWithoutItsWork` cover?

### Answers

1. One area of a repository the survey indexed.
2. `architecture_area`.
3. `theToolReadsOneAreaOfTheCheckoutAndRefusesACallWithoutItsWork` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/ArchitectureToolsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/ArchitectureToolsTest.java) is the first test of `ArchitectureTools`. It exercises the behavior named by that method: the tool reads one area of the checkout and refuses a call without its work.
