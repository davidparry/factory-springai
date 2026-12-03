# DesignFallbackOllamaIT

Integration suite in `factory-app`, package `com.davidparry.factory.live`. Source: [factory-app/src/integration/java/com/davidparry/factory/live/DesignFallbackOllamaIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/live/DesignFallbackOllamaIT.java).

## The suite

A design model the local runtime has never pulled is put aside on Ollama's real 404, the answer a script can only imitate, so the role's next model answers the next call. In a run that next call is the step's retry.

Annotations: `@SpringBootTest`, `@Timeout(value = 5, unit = TimeUnit.MINUTES)`.

How it runs: `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.

Tests:

- `theMissingModelIsPutAsideAndTheNextCallGoesToTheFallback`: The missing model is put aside and the next call goes to the fallback.

Helpers it uses:

- [LiveSteps](../../../../factory-app/src/integration/java/com/davidparry/factory/live/LiveSteps.java): One step of the factory pass outside a run, on its agent's models: the step's template with the values a run gives it, sent through Embabel's `Ai` under the agent's role and id, as `RoleStepModels` sends a run's step.
- [LocalOllama](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/LocalOllama.java): The Ollama runtime on this machine, for the opt-in live suite.

## Training

1. What does `DesignFallbackOllamaIT` prove?
2. Which tests does `DesignFallbackOllamaIT` run?
3. How do you run `DesignFallbackOllamaIT`?

### Answers

1. A design model the local runtime has never pulled is put aside on Ollama's real 404, the answer a script can only imitate, so the role's next model answers the next call.
2. `theMissingModelIsPutAsideAndTheNextCallGoesToTheFallback`.
3. `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.
