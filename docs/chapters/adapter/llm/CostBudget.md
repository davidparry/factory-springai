# CostBudget

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/CostBudget.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/CostBudget.java).

## The type

US dollars one model may spend over a rolling minute, day and month, by every agent together, counted at the prices in its profile. The `TokenLedger` counts this process's spend, or every instance's when they share a `SpendStore`. Any limit may be `null` for none.

Public surface:

- `CostBudget(BigDecimal perMinute, BigDecimal perDay, BigDecimal perMonth)`
- `Long limitMicros(SpendWindow window)`: The limit over `window` in micro-dollars, or `null` for none.
- `static void requirePriced(Map<String, CostBudget> budgets, ModelProfiles profiles)`: Fails when a budget names a model with no prices, whose calls could never count against it.

## Training

1. What is `CostBudget` responsible for?
2. Which methods does `CostBudget` expose?
3. What does the test `limitsAreCountedInMicroDollars` cover?

### Answers

1. US dollars one model may spend over a rolling minute, day and month, by every agent together, counted at the prices in its profile.
2. `limitMicros`, `requirePriced`.
3. `limitsAreCountedInMicroDollars` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/CostBudgetTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/CostBudgetTest.java) is the first test of `CostBudget`. It exercises the behavior named by that method: limits are counted in micro dollars. Other tests in that file: `refusesALimitOfNothingOrLess`, `aBudgetNeedsAModelWithPrices`, `anAgentBudgetNeedsAPricedModel`.
