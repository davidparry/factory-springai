# CliCalls

Package `com.davidparry.factory.adapter.cli`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/cli/CliCalls.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/cli/CliCalls.java).

## The type

Calls `run_command` on the session's command server. The server already refused a path outside its directory, so the text of a refusal is the answer the agent sees.

Public surface:

- `static String run(McpSyncClient client, String command, List<String> arguments)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. `CliCalls.run` uses `McpSyncClient`.

## Training

1. What is `CliCalls` responsible for?
2. Which methods does `CliCalls` expose?
3. What does the test `aCommandSendsTheProgramAndReturnsTheServerText` cover?

### Answers

1. Calls `run_command` on the session's command server.
2. `run`.
3. `aCommandSendsTheProgramAndReturnsTheServerText` in [factory-core/src/test/java/com/davidparry/factory/adapter/cli/CliCallsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/cli/CliCallsTest.java) is the first test of `CliCalls`. It exercises the behavior named by that method: a command sends the program and returns the server text. Other tests in that file: `anErrorResultReturnsTheRefusalAndABlankErrorSaysTheCommandWasRefused`.
