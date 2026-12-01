# ModelLimitsOllamaIT

Integration suite in `factory-app`, package `com.davidparry.factory.live`. Source: [factory-app/src/integration/java/com/davidparry/factory/live/ModelLimitsOllamaIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/live/ModelLimitsOllamaIT.java).

## The suite

The limits check the local profile runs, on the shipped model configuration and the Ollama runtime on this machine: each Ollama model is verified when it is pulled, at the build its profile pins, and reported missing when it is not pulled, and `/actuator/health` says the same while staying up. Anthropic is pointed at a port nothing listens on, so no key leaves the machine and Claude stays unverified.

Annotations: `@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)`, `@ActiveProfiles("local")`, `@Timeout(value = 2, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.

Tests:

- `eachOllamaModelIsVerifiedWhenPulledAndMissingWhenNot`: Each ollama model is verified when pulled and missing when not.
- `healthShowsEachResultAndStaysUp`: Health shows each result and stays up.

Helpers it uses:

- [LocalOllama](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/LocalOllama.java): The Ollama runtime on this machine, for the opt-in live suite.
- [ModelLimitsHealth](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/ModelLimitsHealth.java): The model limits check as `/actuator/health` shows it: the response's status code, the `modelLimits` component's status and each checked model's status, by model name.
- [Unreachable](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/Unreachable.java): A provider address on this machine that refuses every connection, so a test can run with a provider down without a key or a request leaving the machine.

## Training

1. What does `ModelLimitsOllamaIT` prove?
2. Which tests does `ModelLimitsOllamaIT` run?
3. How do you run `ModelLimitsOllamaIT`?

### Answers

1. The limits check the local profile runs, on the shipped model configuration and the Ollama runtime on this machine: each Ollama model is verified when it is pulled, at the build its profile pins, and reported missing when it is not pulled, and `/actuator/health` says the same while staying up.
2. `eachOllamaModelIsVerifiedWhenPulledAndMissingWhenNot`, `healthShowsEachResultAndStaysUp`.
3. `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.
