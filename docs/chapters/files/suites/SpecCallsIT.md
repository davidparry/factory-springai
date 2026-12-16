# SpecCallsIT

Integration suite in `factory-app`, package `com.davidparry.factory.adapter.readiness`. Source: [factory-app/src/integration/java/com/davidparry/factory/adapter/readiness/SpecCallsIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/adapter/readiness/SpecCallsIT.java).

## The suite

The spec MCP server factory-app carries, started as the factory starts it, from the jar's default location with nothing set, on a checkout of its own: the calls the catalog step makes on it, in their order. FakeSpecServer answers them everywhere else, so a build that leaves the jar out of the classes, or a server whose replies `SpecCalls` cannot read, fails here and nowhere else.

Annotations: `@Timeout(value = 2, unit = TimeUnit.MINUTES)`.

How it runs: every `mvn verify` runs it: failsafe runs `**/*IT.java` except `**/*E2EIT.java`, `**/*OllamaIT.java`, `**/*ModelJarsIT.java`, `**/*AnthropicIT.java`.

Tests:

- `theCatalogStepsCallsAreAnsweredByTheServerTheFactoryCarries`: The catalog steps calls are answered by the server the factory carries.

## Training

1. What does `SpecCallsIT` prove?
2. Which tests does `SpecCallsIT` run?
3. How do you run `SpecCallsIT`?

### Answers

1. The spec MCP server factory-app carries, started as the factory starts it, from the jar's default location with nothing set, on a checkout of its own: the calls the catalog step makes on it, in their order.
2. `theCatalogStepsCallsAreAnsweredByTheServerTheFactoryCarries`.
3. every `mvn verify` runs it: failsafe runs `**/*IT.java` except `**/*E2EIT.java`, `**/*OllamaIT.java`, `**/*ModelJarsIT.java`, `**/*AnthropicIT.java`.
