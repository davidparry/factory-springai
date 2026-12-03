# SpendLedger

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/SpendLedger.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/SpendLedger.java).

## The type

Each model's spend, and each agent's on it, in the `SpendStore` every instance shares, and whether a budget's window is used up. Embabel reports each call's tokens and cost once it returns, so a call that crosses a limit is paid for, and the next one moves to another model.

Public surface:

- `SpendLedger(SpendStore store, Clock clock, Map<String, TokenBudget> tokenBudgets, Map<String, CostBudget> costBudgets, Map<String, Map<String, AgentCostBudget>> agentBudgets)`
- `void record(String agent, String model, long tokens, long costMicros)`: Records one call's spend on `model`, and on `agent`'s share of it when it names one.
- `Optional<String> spent(String agent, String model)`: The first budget `agent`'s calls on `model` have used up, if any.

## Training

1. What is `SpendLedger` responsible for?
2. Which methods does `SpendLedger` expose?
3. Which project types use `SpendLedger`?

### Answers

1. Each model's spend, and each agent's on it, in the `SpendStore` every instance shares, and whether a budget's window is used up.
2. `record`, `spent`.
3. [FactoryRoleResolver](FactoryRoleResolver.md), [LlmConfig](../../config/LlmConfig.md) and [ModelEvents](ModelEvents.md).
