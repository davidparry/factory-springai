# SessionCliTools

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/SessionCliTools.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/SessionCliTools.java).

## The type

The command tool, given only to the agents without the spec tools: the architecture survey and the readiness judge. It runs in the calling session's sandbox folder. The model does not name that folder: the work id on the tool context does. The folder holds the session's checkouts, so a command can change a checkout's requirements catalog without the spec server, which is why an agent that writes the requirements is not given it.

Public surface:

- `SessionCliTools(CliSessions sessions)`
- `static SessionCliTools none()`: A tool that answers that no command server is configured, for a composition test.
- `String runCommand(String command, List<String> arguments, ToolContext context)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ToolContext`.** Values carried into a tool call and kept out of the prompt. The factory puts the work id, the slices the agent reads, its long-term scope, the agent id and the attempt's tool-call and MCP ledgers here. FactoryMcpMetaConverter copies only the agent id and the call's id into MCP params._meta. `SessionCliTools.runCommand` uses `ToolContext`.
- **Spring AI `@Tool` and `@ToolParam`.** Marks a Java method as a model tool and names its parameters. Board and memory-search tools are written this way. SessionCliTools uses `Tool` in this file.

## Training

1. What is `SessionCliTools` responsible for?
2. Which methods does `SessionCliTools` expose?
3. What does the test `theToolUsesTheSessionOnTheContextAndRefusesACallWithoutOne` cover?

### Answers

1. The command tool, given only to the agents without the spec tools: the architecture survey and the readiness judge.
2. `none`, `runCommand`.
3. `theToolUsesTheSessionOnTheContextAndRefusesACallWithoutOne` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/SessionCliToolsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/SessionCliToolsTest.java) is the first test of `SessionCliTools`. It exercises the behavior named by that method: the tool uses the session on the context and refuses a call without one. Other tests in that file: `anUnconfiguredServerAnswersWithoutLeavingItsSession`.
