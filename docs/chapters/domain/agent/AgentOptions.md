# AgentOptions

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentOptions.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentOptions.java).

## The type

How one agent's reply is handled, declared with its binding.

Public surface:

- `AgentOptions(boolean factoryRecords, BiConsumer<I, O> evidenceCheck, Function<I, O> computed)`
- `static <I, O> AgentOptions<I, O> defaults()`
- `static <I, O> AgentOptions<I, O> recordedByFactory()`: The factory records the reply.
- `static <I, O> AgentOptions<I, O> checked(BiConsumer<I, O> evidenceCheck)`: The factory records the reply, which is checked against its input inside the model call.
- `static <I, O> AgentOptions<I, O> computedBy(Function<I, O> computed)`: Code computes the reply.

## Training

1. What is `AgentOptions` responsible for?
2. Which methods does `AgentOptions` expose?
3. Which project types use `AgentOptions`?

### Answers

1. How one agent's reply is handled, declared with its binding.
2. `defaults`, `recordedByFactory`, `checked`, `computedBy`.
3. [AgentBinding](AgentBinding.md), [AgentConfig](../../config/AgentConfig.md) and [AgentSpec](AgentSpec.md).
