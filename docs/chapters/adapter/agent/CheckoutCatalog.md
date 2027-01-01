# CheckoutCatalog

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutCatalog.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutCatalog.java).

## The type

Catalog and technical-design writes in a run's checkouts.

Package-private and protected members:

- `List<String> write(BoardView board, CatalogDraft draft)`
- `void beginDesign(BoardView board)`
- `void acceptDesign(BoardView board, String narrative, List<TechnicalRequirement> requirements)`
- `Optional<String> unconfirmed(BoardView board)`
- `Optional<String> confirm(BoardView board)`
- `List<String> criteria(BoardView board)`
- `List<SpecDocument.Entry> existing(BoardView board)`: The requirements the catalogs held when the catalog step first opened them in this session.
- `String release()`
- `void remember(BoardView board)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. CheckoutCatalog uses `McpSyncClient` in this file.

## Training

1. What is `CheckoutCatalog` responsible for?
2. Which package-private or protected methods does `CheckoutCatalog` declare?
3. Which project types use `CheckoutCatalog`?

### Answers

1. Catalog and technical-design writes in a run's checkouts.
2. `write`, `beginDesign`, `acceptDesign`, `unconfirmed`, `confirm`, `criteria`, `existing`, `release`, `remember`.
3. [CheckoutSessions](CheckoutSessions.md).
