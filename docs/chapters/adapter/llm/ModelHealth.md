# ModelHealth

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelHealth.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelHealth.java).

## The type

What this process has learned about each model from its calls: whether it is cooling down after a failure, whether a check took it out of routing, and how many tokens its provider last said were left. A cooldown on a provider, for a rejected key or a spend limit, covers every model on it.

Public surface:

- `ModelHealth(Clock clock)`
- `void coolDown(ResolvedModel model, Duration duration, String reason)`: Leaves `model` alone for `duration`, unless it is already cooling for longer.
- `boolean coolDown(ModelProvider provider, Duration duration, String reason)`: Leaves every model on `provider` alone for `duration`.
- `Optional<Cooling> cooling(ResolvedModel model)`: The cooldown on the model or its provider that ends last, if either is still running.
- `void drop(ResolvedModel model, String reason)`: Takes `model` out of routing because of `reason`, from now until `restore`.
- `void restore(ResolvedModel model)`: Puts `model` back into routing; nothing when it was not out.
- `Optional<Dropped> dropped(ResolvedModel model)`: Why and since when `model` is out of routing, if it is.
- `void headroom(ResolvedModel model, long tokens, Duration reset)`: What the provider reported after a call: `tokens` left until `reset` from now.
- `OptionalLong headroom(ResolvedModel model)`: The tokens the provider last reported left, while its reset time is still ahead.

Nested record `ModelHealth.Cooling`: Left alone until `until` because of `reason`, a failure code such as `rate-limited`.

- `Cooling(Instant until, String reason)`

Nested record `ModelHealth.Dropped`: Out of routing since `since`, because of `reason`, until a later check passes it.

- `Dropped(Instant since, String reason)`

## Training

1. What is `ModelHealth` responsible for?
2. Which methods does `ModelHealth` expose?
3. What does the test `aModelCoolsDownUntilItsTimeAndTheLongerCooldownWins` cover?

### Answers

1. What this process has learned about each model from its calls: whether it is cooling down after a failure, whether a check took it out of routing, and how many tokens its provider last said were left.
2. `coolDown`, `cooling`, `drop`, `restore`, `dropped`, `headroom`.
3. `aModelCoolsDownUntilItsTimeAndTheLongerCooldownWins` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelHealthTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelHealthTest.java) is the first test of `ModelHealth`. It exercises the behavior named by that method: a model cools down until its time and the longer cooldown wins. Other tests in that file: `aProviderCooldownCoversEveryModelOnItAndIsNewOnlyOncePerSpell`, `theCooldownThatEndsLastIsReported`, `aDroppedModelStaysOutWhateverTheClockSaysUntilItIsRestored`, `reportedHeadroomLastsUntilItsReset`.
