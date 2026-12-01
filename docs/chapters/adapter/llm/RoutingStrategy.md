# RoutingStrategy

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/RoutingStrategy.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/RoutingStrategy.java).

## The type

How a category orders its models before each call, set as `factory.models.<category>.strategy`. Models that are cooling down go last in the configured order, and with `factory.models.routing.budget-aware` a model near its budget goes behind the rest; the strategy orders the rest and the models near a budget, each group apart. Ties keep the configured order.

Public surface:

- `ORDERED`: The configured order: the agent's own model, then the category's default when the agent runs on another, then the category's fallbacks.
- `CHEAPEST`: The lowest estimated cost first, at the prices in each profile.
- `BEST_FIT`: The smallest usable window that holds the request first, so a bigger request moves up to a bigger window.

## Training

1. What is `RoutingStrategy` responsible for?
2. Which values does `RoutingStrategy` have?
3. What does the test `aCheapestCategoryTriesTheLowestEstimatedCostFirst` cover?

### Answers

1. How a category orders its models before each call, set as `factory.models.<category>.strategy`.
2. `ORDERED`, `CHEAPEST`, `BEST_FIT`.
3. `aCheapestCategoryTriesTheLowestEstimatedCostFirst` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelRouterTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelRouterTest.java): A `RoutingStrategy.CHEAPEST` category orders its models by each `CallEstimate`'s cost at the profile's prices: free models keep their order, priced ones follow by cost, then unpriced ones, and a model the request does not fit goes last. Another category keeps its order.
