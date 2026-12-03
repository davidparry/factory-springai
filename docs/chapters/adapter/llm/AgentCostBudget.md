# AgentCostBudget

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/AgentCostBudget.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/AgentCostBudget.java).

## The type

US dollars one agent may spend on one model over a rolling minute, day and month, counted at the model's `factory.models.prices`. Any limit may be `null` for none, but not every one.

Public surface:

- `AgentCostBudget(BigDecimal perMinute, BigDecimal perDay, BigDecimal perMonth)`
- `Long limitMicros(SpendWindow window)`: The limit over `window` in micro-dollars, or `null` for none.

## Training

1. What is `AgentCostBudget` responsible for?
2. Which methods does `AgentCostBudget` expose?
3. Which project types use `AgentCostBudget`?

### Answers

1. US dollars one agent may spend on one model over a rolling minute, day and month, counted at the model's `factory.models.prices`.
2. `limitMicros`.
3. [ModelsProperties](../../config/ModelsProperties.md) and [SpendLedger](SpendLedger.md).
