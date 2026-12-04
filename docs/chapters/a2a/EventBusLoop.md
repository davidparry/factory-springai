# EventBusLoop

Package `com.davidparry.factory.a2a`. Source: [factory-app/src/main/java/com/davidparry/factory/a2a/EventBusLoop.java](../../../factory-app/src/main/java/com/davidparry/factory/a2a/EventBusLoop.java).

## The type

The A2A SDK's event bus processor, which saves each task event to the store and hands it to the task's queues. It runs on a thread the server stops on close: the SDK's own start makes a thread only CDI would stop. Push notifications are off, and the sender that would ignore them runs on the loop's thread rather than the common pool.

Public surface:

- `void start()`
- `void close()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **A2A Java SDK.** The server side of the Agent2Agent protocol: the agent card, JSON-RPC requests, and tasks with their statuses and artifacts. The A2A server wires its task store, event bus and request handler by hand, as plain objects rather than beans. EventBusLoop extends `MainEventBusProcessor`.

## Training

1. What is `EventBusLoop` responsible for?
2. Which methods does `EventBusLoop` expose?
3. Which project types use `EventBusLoop`?

### Answers

1. The A2A SDK's event bus processor, which saves each task event to the store and hands it to the task's queues.
2. `start`, `close`.
3. [A2aServer](A2aServer.md).
