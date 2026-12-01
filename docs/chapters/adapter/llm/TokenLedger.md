# TokenLedger

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/TokenLedger.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/TokenLedger.java).

## The type

What each model has spent, in tokens and in micro-dollars, and what each agent spent on it, which the router checks against `factory.models.token-budgets`, `cost-budgets` and `agent-cost-budgets`. `InMemoryTokenLedger` counts one process; `StoreTokenLedger` counts every instance that shares its `SpendStore`.

Public surface:

- `void record(AgentId agent, String model, long tokens, long costMicros, Instant at)`: Records `tokens` costing `costMicros`, spent by `agent` on `model` at `at`.
- `Spend spentSince(String model, Instant since)`: What `model` spent at or after `since`, for every agent together.
- `Spend spentSince(AgentId agent, String model, Instant since)`: What `agent` spent on `model` at or after `since`.

Nested record `TokenLedger.Spend`: Tokens, prompt and completion together, and what they cost in micro-dollars.

- `Spend(long tokens, long costMicros)`

Implemented by [InMemoryTokenLedger](InMemoryTokenLedger.md) and [StoreTokenLedger](StoreTokenLedger.md).

## Training

1. What is `TokenLedger` responsible for?
2. Which methods does `TokenLedger` expose?
3. Which classes implement `TokenLedger`?

### Answers

1. What each model has spent, in tokens and in micro-dollars, and what each agent spent on it, which the router checks against `factory.models.token-budgets`, `cost-budgets` and `agent-cost-budgets`.
2. `record`, `spentSince`.
3. `InMemoryTokenLedger`, `StoreTokenLedger`.
