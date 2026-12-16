# GitCalls

Package `com.davidparry.factory.adapter.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/readiness/GitCalls.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/readiness/GitCalls.java).

## The type

Calls `clone_repository` on the local git MCP server, through `McpCalls`. The server chooses the directory from the session id. A refused URL becomes an `IllegalArgumentException` whose message is the clarification the run asks.

Public surface:

- `static String clone(McpSyncClient client, String url, String session, AgentId step, AgentObserver observer)`
- `static String text(CallToolResult result)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. `GitCalls.clone` uses `McpSyncClient`.

## Training

1. What is `GitCalls` responsible for?
2. Which methods does `GitCalls` expose?
3. What does the test `aSuccessfulCloneReturnsTheServerTextAndIsCountedUnderItsStep` cover?

### Answers

1. Calls `clone_repository` on the local git MCP server, through `McpCalls`.
2. `clone`, `text`.
3. `aSuccessfulCloneReturnsTheServerTextAndIsCountedUnderItsStep` in [factory-core/src/test/java/com/davidparry/factory/adapter/readiness/GitCallsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/readiness/GitCallsTest.java) is the first test of `GitCalls`. It exercises the behavior named by that method: a successful clone returns the server text and is counted under its step. Other tests in that file: `anErrorOrAnEmptyResultBecomesAClarification`, `everyTextPartOfAResultIsReadAndJoinedByALine`.
