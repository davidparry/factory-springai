# CheckoutSecurity

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutSecurity.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutSecurity.java).

## The type

The deterministic security evidence of each checkout, read through `security_inspect` on its spec server. A missing server or a refusal is a note in the summary, never an exception.

Package-private and protected members:

- `static SecurityEvidence of(List<Path> checkouts, SpecSessions spec, AgentObserver observer)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. CheckoutSecurity uses `McpSyncClient` in this file.

## Training

1. What is `CheckoutSecurity` responsible for?
2. Which package-private or protected methods does `CheckoutSecurity` declare?
3. Which project types use `CheckoutSecurity`?

### Answers

1. The deterministic security evidence of each checkout, read through `security_inspect` on its spec server.
2. `of`.
3. [CheckoutSessions](CheckoutSessions.md).
