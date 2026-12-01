# DesignFallbackOllamaIT

Integration suite in `factory-app`, package `com.davidparry.factory.live`. Source: [factory-app/src/integration/java/com/davidparry/factory/live/DesignFallbackOllamaIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/live/DesignFallbackOllamaIT.java).

## The suite

A design model the local runtime has never pulled hands the call to the next model in its category, on real Ollama calls: the 404 a script can only imitate.

Annotations: `@SpringBootTest`, `@Timeout(value = 5, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.

Tests:

- `theMissingModelsCallIsAnsweredByTheFallback`: The missing models call is answered by the fallback.

Helpers it uses:

- [LocalOllama](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/LocalOllama.java): The Ollama runtime on this machine, for the opt-in live suite.

## Training

1. What does `DesignFallbackOllamaIT` prove?
2. Which tests does `DesignFallbackOllamaIT` run?
3. How do you run `DesignFallbackOllamaIT`?

### Answers

1. A design model the local runtime has never pulled hands the call to the next model in its category, on real Ollama calls: the 404 a script can only imitate.
2. `theMissingModelsCallIsAnsweredByTheFallback`.
3. `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.
