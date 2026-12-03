# InMemorySpendStore

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/InMemorySpendStore.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/InMemorySpendStore.java).

## The type

Spend in this process only, kept for the longest window, a month.

Public surface:

- `void add(String key, Instant at, long tokens, long costMicros)`
- `List<Entry> since(String key, Instant since)`

## Training

1. What is `InMemorySpendStore` responsible for?
2. Which methods does `InMemorySpendStore` expose?
3. Which project types use `InMemorySpendStore`?

### Answers

1. Spend in this process only, kept for the longest window, a month.
2. `add`, `since`.
3. [LlmConfig](../../config/LlmConfig.md).
