# PackagedJarIT

Integration suite in `factory-app`, package `com.davidparry.factory.backend`. Source: [factory-app/src/integration/java/com/davidparry/factory/backend/PackagedJarIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/backend/PackagedJarIT.java).

## The suite

The jar this build packaged, started in a JVM of its own on nothing but what the jar holds. Every other test runs on the test classpath, which has every module and all they depend on, so a class the jar leaves out fails here and nowhere else, as one can when a build leaves a module out: CI runs this test on the Cloud Foundry jar too. The model check asks the provider of every model the configuration names, Claude's among them, so it answers only when each provider's client loads; LocalLimitsCheckIT runs the same check on the test classpath. The providers point at a port nothing listens on, so no call leaves the machine. Anthropic and Ollama come back unverified; OpenAI publishes no limits, so its check is profile-only.

Annotations: `@Timeout(value = 2, unit = TimeUnit.MINUTES)`.

How it runs: every `mvn verify` runs it: failsafe runs `**/*IT.java` except `**/*E2EIT.java`, `**/*OllamaIT.java`, `**/*ModelJarsIT.java`, `**/*AnthropicIT.java`.

Tests:

- `theModelCheckAsksEveryProviderFromThePackagedJar`: The model check asks every provider from the packaged jar.

## Training

1. What does `PackagedJarIT` prove?
2. Which tests does `PackagedJarIT` run?
3. How do you run `PackagedJarIT`?

### Answers

1. The jar this build packaged, started in a JVM of its own on nothing but what the jar holds.
2. `theModelCheckAsksEveryProviderFromThePackagedJar`.
3. every `mvn verify` runs it: failsafe runs `**/*IT.java` except `**/*E2EIT.java`, `**/*OllamaIT.java`, `**/*ModelJarsIT.java`, `**/*AnthropicIT.java`.
