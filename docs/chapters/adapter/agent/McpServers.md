# McpServers

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/McpServers.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/McpServers.java).

## The type

Finds one MCP server by a tool it lists. A server that fails to list its tools is asked once more, so a transient failure does not hide it for the rest of the run.

Package-private and protected members:

- `static McpSyncClient find(List<McpSyncClient> clients, String tool)`: The first client that lists `tool`, or `null` when none does.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. McpServers uses `McpSyncClient` in this file.

## Training

1. What is `McpServers` responsible for?
2. Which package-private or protected methods does `McpServers` declare?
3. What does the test `aServerThatFailsOnceIsFoundOnTheRetry` cover?

### Answers

1. Finds one MCP server by a tool it lists.
2. `find`.
3. `aServerThatFailsOnceIsFoundOnTheRetry` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/McpServersTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/McpServersTest.java) is the first test of `McpServers`. It exercises the behavior named by that method: a server that fails once is found on the retry. Other tests in that file: `aServerThatKeepsFailingIsSkipped`, `aServerThatDoesNotListTheToolIsSkipped`.
