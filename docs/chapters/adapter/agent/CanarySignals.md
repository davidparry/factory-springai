# CanarySignals

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CanarySignals.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CanarySignals.java).

## The type

What `ReadinessCanary` hears from the factory's own agent calls: which models have answered and when the last one did, and which models' guardrail refusals spiked. `CanarySettings.spike()` refusals on one model within `CanarySettings.spikeWindow()`, schema failures among them, mark it until the canary takes the mark. The canary's own calls go to an observer of their own, so they are not heard here.

Public surface:

- `CanarySignals(Clock clock, CanarySettings settings)`
- `void modelTokens(AgentId agent, String model, PromptUsage prompt, long completionTokens)`
- `void guardrailViolated(AgentId agent, String model, ReasonCode rule)`
- `boolean used(String model)`: Whether the factory has called `model` since it started.
- `boolean takeSpike(String model)`: Whether `model`'s refusals spiked since the last time this was asked; asking clears the mark.
- `boolean idle(Instant now, Duration idleAfter)`: Whether no model has answered for `idleAfter` before `now`.

## Training

1. What is `CanarySignals` responsible for?
2. Which methods does `CanarySignals` expose?
3. What does the test `aModelIsUsedOnceTheFactoryHasCalledItAndTheFactoryIsIdleAfterItsLastCall` cover?

### Answers

1. What `ReadinessCanary` hears from the factory's own agent calls: which models have answered and when the last one did, and which models' guardrail refusals spiked.
2. `modelTokens`, `guardrailViolated`, `used`, `takeSpike`, `idle`.
3. `aModelIsUsedOnceTheFactoryHasCalledItAndTheFactoryIsIdleAfterItsLastCall` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/CanarySignalsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/CanarySignalsTest.java) is the first test of `CanarySignals`. It exercises the behavior named by that method: a model is used once the factory has called it and the factory is idle after its last call. Other tests in that file: `refusalsSpikeWhenEnoughOfThemFallInTheWindow`, `theSignalsNeedAClock`.
