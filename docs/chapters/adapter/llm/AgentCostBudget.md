# AgentCostBudget

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/AgentCostBudget.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/AgentCostBudget.java).

## The type

US dollars one agent may spend on one model, counted at the prices in the model's profile: on one call, which is the model's answer for one step attempt with every request of its tool loop and schema repairs, and over a rolling minute, day and month. Any limit may be `null` for none, but not every one.

Public surface:

- `AgentCostBudget(BigDecimal perCall, BigDecimal perMinute, BigDecimal perDay, BigDecimal perMonth)`
- `Long perCallMicros()`: The limit on one call in micro-dollars, or `null` for none.
- `Long limitMicros(SpendWindow window)`: The limit over `window` in micro-dollars, or `null` for none.
- `static void requirePriced(Map<String, Map<String, AgentCostBudget>> budgets, ModelProfiles profiles)`: Fails when a budget names a model with no prices, whose calls could never count against it.

## Training

1. What is `AgentCostBudget` responsible for?
2. Which methods does `AgentCostBudget` expose?
3. What does the test `anAgentsCostBudgetCountsOnlyItsOwnCallsOnThatModel` cover?

### Answers

1. US dollars one agent may spend on one model, counted at the prices in the model's profile: on one call, which is the model's answer for one step attempt with every request of its tool loop and schema repairs, and over a rolling minute, day and month.
2. `perCallMicros`, `limitMicros`, `requirePriced`.
3. `anAgentsCostBudgetCountsOnlyItsOwnCallsOnThatModel` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelRouterTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelRouterTest.java): An `AgentCostBudget` counts only that agent's calls on that model: another agent's spend there does not count against it, neither another agent nor the agent on another model is limited by it, and a day later the spend has left its window.
