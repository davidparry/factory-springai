# RoutingScenarioOllamaIT

Integration suite in `factory-app`, package `com.davidparry.factory.live`. Source: [factory-app/src/integration/java/com/davidparry/factory/live/RoutingScenarioOllamaIT.java](../../../../factory-app/src/integration/java/com/davidparry/factory/live/RoutingScenarioOllamaIT.java).

## The suite

One scenario, three ways to pick a model, end to end on the local Ollama runtime. The same three requests, a short story, a long story and then the short story again, each run through readiness and then `design.components`, once per routing strategy: ordered tries the best model first, cheapest the lowest reserved cost, best-fit the smallest window that holds the request. The models that answered are compared in `target/routing-scenario.md`. This checks that the real judge and designer produce usable answers. `RoutingScenarioTest` checks exact routes and accounting with scripted replies through the real router.

How it runs: `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.

Tests:

- `eachRequestIsReadyAndProducesAComponentDraft`: Each request is ready and produces a component draft.

Helpers it uses:

- [LocalOllama](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/LocalOllama.java): The Ollama runtime on this machine, for the opt-in live suite.
- [Unreachable](../../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/Unreachable.java): A provider address on this machine that refuses every connection, so a test can run with a provider down without a key or a request leaving the machine.

## Training

1. What does `RoutingScenarioOllamaIT` prove?
2. Which tests does `RoutingScenarioOllamaIT` run?
3. How do you run `RoutingScenarioOllamaIT`?

### Answers

1. One scenario, three ways to pick a model, end to end on the local Ollama runtime.
2. `eachRequestIsReadyAndProducesAComponentDraft`.
3. `mvn verify -Pollama` runs it: that profile's failsafe run includes `**/*OllamaIT.java`. Live review on real models in the local Ollama runtime.
