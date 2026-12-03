# ModelCooldowns

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelCooldowns.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelCooldowns.java).

## The type

The models a failed call put on cooldown in this process, and until when. A model on cooldown is passed over while another of the role's models can take the call.

Public surface:

- `ModelCooldowns(Clock clock, Duration length)`
- `void cool(String model)`: Puts `model` on cooldown from now.
- `boolean cooling(String model)`: Whether `model` is on cooldown now.

## Training

1. What is `ModelCooldowns` responsible for?
2. Which methods does `ModelCooldowns` expose?
3. Which project types use `ModelCooldowns`?

### Answers

1. The models a failed call put on cooldown in this process, and until when.
2. `cool`, `cooling`.
3. [FactoryRoleResolver](FactoryRoleResolver.md), [LlmConfig](../../config/LlmConfig.md) and [ModelEvents](ModelEvents.md).
