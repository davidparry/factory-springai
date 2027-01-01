# CheckoutDeliveryWork

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutDeliveryWork.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutDeliveryWork.java).

## The type

Production edits, verification and requirement marks in a run's checkouts.

Package-private and protected members:

- `DeliveryEvidence applyDelivery(BoardView board, DevelopmentDraft draft)`
- `String deliveryFingerprint(BoardView board)`
- `TestRun verifyDelivery(BoardView board, ProjectFacts.Target target)`
- `void markDelivered(BoardView board, List<SpecRequirement> requirements)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. CheckoutDeliveryWork uses `McpSyncClient` in this file.

## Training

1. What is `CheckoutDeliveryWork` responsible for?
2. Which package-private or protected methods does `CheckoutDeliveryWork` declare?
3. Which project types use `CheckoutDeliveryWork`?

### Answers

1. Production edits, verification and requirement marks in a run's checkouts.
2. `applyDelivery`, `deliveryFingerprint`, `verifyDelivery`, `markDelivered`.
3. [CheckoutSessions](CheckoutSessions.md).
