# A2aController

Package `com.davidparry.factory.a2a`. Source: [factory-app/src/main/java/com/davidparry/factory/a2a/A2aController.java](../../../factory-app/src/main/java/com/davidparry/factory/a2a/A2aController.java).

## The type

The A2A endpoints: JSON-RPC at `/a2a`, behind the run token as `/api/runs` is, and the agent card at `/.well-known/agent-card.json`, which any caller may read. The card gives `factory.a2a.url` as the server's address, or the address the card was fetched from when that is empty. Every JSON-RPC answer is a 200, an error response included.

Annotations: `@RestController`, `@ConditionalOnBooleanProperty("factory.a2a.enabled")`.

Package-private and protected members:

- `String call(String body, HttpHeaders headers)`
- `String card(HttpServletRequest request)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. A2aController uses `HttpServletRequest` in this file.
- **A2A Java SDK.** The server side of the Agent2Agent protocol: the agent card, JSON-RPC requests, and tasks with their statuses and artifacts. The A2A server wires its task store, event bus and request handler by hand, as plain objects rather than beans. A2aController uses `JsonProcessingException` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. A2aController uses `Value` in this file.

## Training

1. What is `A2aController` responsible for?
2. Which package-private or protected methods does `A2aController` declare?
3. Which tests use `A2aController`?

### Answers

1. The A2A endpoints: JSON-RPC at `/a2a`, behind the run token as `/api/runs` is, and the agent card at `/.well-known/agent-card.json`, which any caller may read.
2. `call`, `card`.
3. [A2aConfigTest](../../../factory-app/src/test/java/com/davidparry/factory/a2a/A2aConfigTest.java) and [A2aServerTest](../../../factory-app/src/test/java/com/davidparry/factory/a2a/A2aServerTest.java).
