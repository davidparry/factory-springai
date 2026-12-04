# JsonRpcTransport

Package `com.davidparry.factory.a2a`. Source: [factory-app/src/main/java/com/davidparry/factory/a2a/JsonRpcTransport.java](../../../factory-app/src/main/java/com/davidparry/factory/a2a/JsonRpcTransport.java).

## The type

Tells the A2A SDK that this server speaks JSON-RPC. The SDK finds it with the service loader and refuses an agent card whose interfaces name a transport no such entry offers.

Public surface:

- `String getTransportProtocol()`

Registered as a `TransportMetadata` service in [META-INF/services/org.a2aproject.sdk.server.TransportMetadata](../../../factory-app/src/main/resources/META-INF/services/org.a2aproject.sdk.server.TransportMetadata).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **A2A Java SDK.** The server side of the Agent2Agent protocol: the agent card, JSON-RPC requests, and tasks with their statuses and artifacts. The A2A server wires its task store, event bus and request handler by hand, as plain objects rather than beans. JsonRpcTransport implements `TransportMetadata`.

## Training

1. What is `JsonRpcTransport` responsible for?
2. Which methods does `JsonRpcTransport` expose?
3. How is `JsonRpcTransport` registered?

### Answers

1. Tells the A2A SDK that this server speaks JSON-RPC.
2. `getTransportProtocol`.
3. [META-INF/services/org.a2aproject.sdk.server.TransportMetadata](../../../factory-app/src/main/resources/META-INF/services/org.a2aproject.sdk.server.TransportMetadata) in `factory-app` names it, so `ServiceLoader` loads it as a `TransportMetadata` service.
