# CheckoutDiscovery

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutDiscovery.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutDiscovery.java).

## The type

Finds the git and client MCP servers a checkout uses. A lookup that finds none is tried again on the next call, so a server that was briefly down is not hidden for the rest of the run.

Package-private and protected members:

- `McpSyncClient git()`
- `McpSyncClient client()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. CheckoutDiscovery uses `McpSyncClient` in this file.

## Training

1. What is `CheckoutDiscovery` responsible for?
2. Which package-private or protected methods does `CheckoutDiscovery` declare?
3. What does the test `aMissingServerIsLookedUpAgain` cover?

### Answers

1. Finds the git and client MCP servers a checkout uses.
2. `git`, `client`.
3. `aMissingServerIsLookedUpAgain` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/CheckoutDiscoveryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/CheckoutDiscoveryTest.java) is the first test of `CheckoutDiscovery`. It exercises the behavior named by that method: a missing server is looked up again. Other tests in that file: `aFoundServerIsKept`.
