# McpCalls

Package `com.davidparry.factory.adapter.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/readiness/McpCalls.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/readiness/McpCalls.java).

## The type

The calls the factory makes on its local MCP servers itself, outside a model's tool loop: the clone in `GitCalls` and the project lookup in `ClientCalls`. Each is counted and timed under the step it serves and the tool it calls, `TRACED` when the server answered and `FAILED` when the call threw or the server reported an error.

Public surface:

- `String TRACED = "traced"`: The outcome of a call the server answered.
- `String FAILED = "failed"`: The outcome of a call that threw, or that the server answered with an error.
- `static CallToolResult call(McpSyncClient client, CallToolRequest request, AgentId step, AgentObserver observer)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. `McpCalls.call` uses `McpSyncClient`.

## Training

1. What is `McpCalls` responsible for?
2. Which methods does `McpCalls` expose?
3. What does the test `anAnsweredCallIsTracedAndAnErrorOrAThrowIsFailedEachCountedAndTimedUnderItsStep` cover?

### Answers

1. The calls the factory makes on its local MCP servers itself, outside a model's tool loop: the clone in `GitCalls` and the project lookup in `ClientCalls`.
2. `call`.
3. `anAnsweredCallIsTracedAndAnErrorOrAThrowIsFailedEachCountedAndTimedUnderItsStep` in [factory-core/src/test/java/com/davidparry/factory/adapter/readiness/McpCallsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/readiness/McpCallsTest.java) is the first test of `McpCalls`. It exercises the behavior named by that method: an answered call is traced and an error or a throw is failed each counted and timed under its step. Other tests in that file: `aCallNeedsTheStepItServesAndAnObserverBeforeItIsSent`.
