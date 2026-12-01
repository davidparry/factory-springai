# PinnedBuildOllamaIT

Integration suite in `factory-app`, package `com.davidparry.factory.live`. Source: [factory-app/src/integration/java/com/davidparry/factory/live/PinnedBuildOllamaIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/live/PinnedBuildOllamaIT.java).

## The suite

A model whose pulled build is not the one its profile pins is disabled, on the digest Ollama itself reports: the judge's profile pins a build no registry serves, so its call is refused before a prompt is sent and `/actuator/health` is out of service, while design's fallback, pulled at the build its profile pins, stays verified. Anthropic is pointed at a port nothing listens on, so no key leaves the machine. No model is called.

Annotations: `@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)`, `@ActiveProfiles("local")`, `@Timeout(value = 2, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.

Tests:

- `theJudgeIsDisabledOnTheBuildOllamaReportsAndTheFallbackIsVerified`: The judge is disabled on the build ollama reports and the fallback is verified.
- `theJudgeIsRefusedBeforeAPromptIsSent`: The judge is refused before a prompt is sent.
- `healthIsOutOfServiceWhileTheJudgeIsOnAnotherBuild`: Health is out of service while the judge is on another build.

Helpers it uses:

- [LocalOllama](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/LocalOllama.java): The Ollama runtime on this machine, for the opt-in live suite.
- [ModelLimitsHealth](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/ModelLimitsHealth.java): The model limits check as `/actuator/health` shows it: the response's status code, the `modelLimits` component's status and each checked model's status, by model name.
- [Unreachable](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/Unreachable.java): A provider address on this machine that refuses every connection, so a test can run with a provider down without a key or a request leaving the machine.

## Training

1. What does `PinnedBuildOllamaIT` prove?
2. Which tests does `PinnedBuildOllamaIT` run?
3. How do you run `PinnedBuildOllamaIT`?

### Answers

1. A model whose pulled build is not the one its profile pins is disabled, on the digest Ollama itself reports: the judge's profile pins a build no registry serves, so its call is refused before a prompt is sent and `/actuator/health` is out of service, while design's fallback, pulled at the build its profile pins, stays verified.
2. `theJudgeIsDisabledOnTheBuildOllamaReportsAndTheFallbackIsVerified`, `theJudgeIsRefusedBeforeAPromptIsSent`, `healthIsOutOfServiceWhileTheJudgeIsOnAnotherBuild`.
3. `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.
