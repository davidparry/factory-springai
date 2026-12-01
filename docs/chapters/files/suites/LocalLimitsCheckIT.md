# LocalLimitsCheckIT

Integration suite in `factory-app`, package `com.davidparry.factory.adapter.llm`. Source: [factory-app/src/integration/java/com/davidparry/factory/adapter/llm/LocalLimitsCheckIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/adapter/llm/LocalLimitsCheckIT.java).

## The suite

The limits check the local profile runs, with Anthropic and Ollama both down: every model an agent may run on is asked for, none is refused for it, and `/actuator/health` shows each result and stays up. Nothing leaves this machine, so it runs in every build; the live suite runs the same check against the local Ollama runtime (`ModelLimitsOllamaIT`).

Annotations: `@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)`, `@ActiveProfiles("local")`, `@Timeout(value = 2, unit = TimeUnit.MINUTES)`.

How it runs: every `mvn verify` runs it: failsafe runs `**/*IT.java` except `**/*E2EIT.java`, `**/*OllamaIT.java`, `**/*ModelJarsIT.java`, `**/*AnthropicIT.java`.

Tests:

- `everyModelIsAskedForAndStaysUsableWhileItsProviderIsDown`: Every model is asked for and stays usable while its provider is down.
- `healthShowsEachModelUnverifiedAndStaysUp`: Health shows each model unverified and stays up.

Helpers it uses:

- [ModelLimitsHealth](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/ModelLimitsHealth.java): The model limits check as `/actuator/health` shows it: the response's status code, the `modelLimits` component's status and each checked model's status, by model name.
- [Unreachable](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/Unreachable.java): A provider address on this machine that refuses every connection, so a test can run with a provider down without a key or a request leaving the machine.

## Training

1. What does `LocalLimitsCheckIT` prove?
2. Which tests does `LocalLimitsCheckIT` run?
3. How do you run `LocalLimitsCheckIT`?

### Answers

1. The limits check the local profile runs, with Anthropic and Ollama both down: every model an agent may run on is asked for, none is refused for it, and `/actuator/health` shows each result and stays up.
2. `everyModelIsAskedForAndStaysUsableWhileItsProviderIsDown`, `healthShowsEachModelUnverifiedAndStaysUp`.
3. every `mvn verify` runs it: failsafe runs `**/*IT.java` except `**/*E2EIT.java`, `**/*OllamaIT.java`, `**/*ModelJarsIT.java`, `**/*AnthropicIT.java`.
