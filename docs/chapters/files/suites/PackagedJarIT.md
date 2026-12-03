# PackagedJarIT

Integration suite in `factory-app`, package `com.davidparry.factory.backend`. Source: [factory-app/src/integration/java/com/davidparry/factory/backend/PackagedJarIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/backend/PackagedJarIT.java).

## The suite

The jar this build packaged, started in a JVM of its own on nothing but what the jar holds. Every other test runs on the test classpath, which has every module and all they depend on, so a class the jar leaves out fails here and nowhere else, as one can when a build leaves a module out: CI runs this test on the Cloud Foundry jar too. The factory builds the service of every model the configuration names at startup, through each provider's own client, and registers it with Embabel, which lists them; so a jar that starts has a service for every model it names. The providers point at a port nothing listens on, so no call leaves the machine.

Annotations: `@Timeout(value = 2, unit = TimeUnit.MINUTES)`.

How it runs: every `mvn verify` runs it: failsafe runs `**/*IT.java` except `**/*E2EIT.java`, `**/*OllamaIT.java`, `**/*ModelJarsIT.java`, `**/*AnthropicIT.java`.

Tests:

- `thePackagedJarStartsWithAServiceForEveryModelItNames`: The packaged jar starts with a service for every model it names.

## Training

1. What does `PackagedJarIT` prove?
2. Which tests does `PackagedJarIT` run?
3. How do you run `PackagedJarIT`?

### Answers

1. The jar this build packaged, started in a JVM of its own on nothing but what the jar holds.
2. `thePackagedJarStartsWithAServiceForEveryModelItNames`.
3. every `mvn verify` runs it: failsafe runs `**/*IT.java` except `**/*E2EIT.java`, `**/*OllamaIT.java`, `**/*ModelJarsIT.java`, `**/*AnthropicIT.java`.
