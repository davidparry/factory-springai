# ClientCalls

Package `com.davidparry.factory.adapter.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/readiness/ClientCalls.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/readiness/ClientCalls.java).

## The type

Calls `repositories_for_client` on the local client MCP server. The reply is the project URLs, one per line, or a sentence when the client id maps to none.

Public surface:

- `static String repositories(McpSyncClient client, String clientId)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol client. The factory calls clone_repository on the local git server for the checkout the catalog tools then write. `ClientCalls.repositories` uses `McpSyncClient`.

## Training

1. What is `ClientCalls` responsible for?
2. Which methods does `ClientCalls` expose?
3. What does the test `theClientIdIsSentAndTheProjectUrlsComeBack` cover?

### Answers

1. Calls `repositories_for_client` on the local client MCP server.
2. `repositories`.
3. `theClientIdIsSentAndTheProjectUrlsComeBack` in [factory-core/src/test/java/com/davidparry/factory/adapter/readiness/ClientCallsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/readiness/ClientCallsTest.java) is the first test of `ClientCalls`. It exercises the behavior named by that method: the client id is sent and the project urls come back.
