# DisabledModelOllamaIT

Integration suite in `factory-app`, package `com.davidparry.factory.live`. Source: [factory-app/src/integration/java/com/davidparry/factory/live/DisabledModelOllamaIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/live/DisabledModelOllamaIT.java).

## The suite

A profile that claims a larger window than its local model serves disables the model, on what Ollama itself reports: the judge's call is refused before a prompt is sent, design passes over its fallback, and `/actuator/health` is out of service while a category's own model is disabled. Anthropic is pointed at a port nothing listens on, so design's own model fails as unreachable and no key leaves the machine. No model is called.

Annotations: `@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)`, `@ActiveProfiles("local")`, `@Timeout(value = 2, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.

Tests:

- `bothModelsAreDisabledOnTheWindowOllamaReports`: Both models are disabled on the window ollama reports.
- `theJudgeIsRefusedBeforeAPromptIsSent`: The judge is refused before a prompt is sent.
- `designPassesOverItsDisabledFallbackWhenClaudeCannotBeReached`: Design passes over its disabled fallback when claude cannot be reached.
- `healthIsOutOfServiceWhileTheJudgeIsDisabled`: Health is out of service while the judge is disabled.

Helpers it uses:

- [LocalOllama](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/LocalOllama.java): The Ollama runtime on this machine, for the opt-in live suite.
- [ModelLimitsHealth](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/ModelLimitsHealth.java): The model limits check as `/actuator/health` shows it: the response's status code, the `modelLimits` component's status and each checked model's status, by model name.
- [Unreachable](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/Unreachable.java): A provider address on this machine that refuses every connection, so a test can run with a provider down without a key or a request leaving the machine.

## Training

1. What does `DisabledModelOllamaIT` prove?
2. Which tests does `DisabledModelOllamaIT` run?
3. How do you run `DisabledModelOllamaIT`?

### Answers

1. A profile that claims a larger window than its local model serves disables the model, on what Ollama itself reports: the judge's call is refused before a prompt is sent, design passes over its fallback, and `/actuator/health` is out of service while a category's own model is disabled.
2. `bothModelsAreDisabledOnTheWindowOllamaReports`, `theJudgeIsRefusedBeforeAPromptIsSent`, `designPassesOverItsDisabledFallbackWhenClaudeCannotBeReached`, `healthIsOutOfServiceWhileTheJudgeIsDisabled`.
3. `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.
