# PromptCacheOllamaIT

Integration suite in `factory-app`, package `com.davidparry.factory.live`. Source: [factory-app/src/integration/java/com/davidparry/factory/live/PromptCacheOllamaIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/live/PromptCacheOllamaIT.java).

## The suite

Ollama counts a prompt in full even when a loaded model reads most of it from its cache. A pass's token budget (`factory.runs.max-tokens`) and its spend entries count the prompt tokens a reply reports, so a count of only the tokens evaluated, as Ollama 0.30.0 and 0.30.1 reported, would leave most of every prompt the cache sped up out of both. The two calls go through the Embabel service the factory builds for the model, with the options it sends: the window, the keep-alive and `truncate: false`.

Annotations: `@SpringBootTest`, `@ActiveProfiles("local")`, `@Timeout(value = 5, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.

Tests:

- `aPromptReadFromTheCacheIsStillCountedInFull`: A prompt read from the cache is still counted in full.

Helpers it uses:

- [LocalOllama](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/LocalOllama.java): The Ollama runtime on this machine, for the opt-in live suite.
- [Unreachable](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/Unreachable.java): A provider address on this machine that refuses every connection, so a test can run with a provider down without a key or a request leaving the machine.

## Training

1. What does `PromptCacheOllamaIT` prove?
2. Which tests does `PromptCacheOllamaIT` run?
3. How do you run `PromptCacheOllamaIT`?

### Answers

1. Ollama counts a prompt in full even when a loaded model reads most of it from its cache.
2. `aPromptReadFromTheCacheIsStillCountedInFull`.
3. `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.
