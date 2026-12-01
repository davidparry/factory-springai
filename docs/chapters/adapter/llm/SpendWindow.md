# SpendWindow

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/SpendWindow.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/SpendWindow.java).

## The type

The rolling windows token and cost budgets cap spend over, for a model or for one agent on it. A month is 30 days.

Public surface:

- `MINUTE(Duration.ofMinutes(1))`
- `DAY(Duration.ofDays(1))`
- `MONTH(Duration.ofDays(30))`
- `Duration length()`

## Training

1. What is `SpendWindow` responsible for?
2. Which methods does `SpendWindow` expose?
3. Which project types use `SpendWindow`?

### Answers

1. The rolling windows token and cost budgets cap spend over, for a model or for one agent on it.
2. `length`.
3. [AgentCostBudget](AgentCostBudget.md), [CostBudget](CostBudget.md), [InMemoryTokenLedger](InMemoryTokenLedger.md), [ModelRouter](ModelRouter.md) and [TokenBudget](TokenBudget.md).
