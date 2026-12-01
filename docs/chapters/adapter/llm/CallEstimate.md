# CallEstimate

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/CallEstimate.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/CallEstimate.java).

## The type

What the next call on one of an agent's models is expected to take, before its prompt is planned: the fixed prompt and the task, the reply reserved for it, the tokens a call on the model may occupy, and whether the request fits them. `ModelRouter.order` orders an agent's models by these estimates.

Public surface:

- `CallEstimate(ResolvedModel model, long promptTokens, long outputTokens, int usable, boolean fits)`
- `long costMicros()`: Micro-dollars at the model's prices, if the call cost the most it can; 0 when unpriced.

## Training

1. What is `CallEstimate` responsible for?
2. Which methods does `CallEstimate` expose?
3. What does the test `aCheapestCategoryTriesTheLowestEstimatedCostFirst` cover?

### Answers

1. What the next call on one of an agent's models is expected to take, before its prompt is planned: the fixed prompt and the task, the reply reserved for it, the tokens a call on the model may occupy, and whether the request fits them.
2. `costMicros`.
3. `aCheapestCategoryTriesTheLowestEstimatedCostFirst` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelRouterTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelRouterTest.java): A `RoutingStrategy.CHEAPEST` category orders its models by each `CallEstimate`'s cost at the profile's prices: free models keep their order, priced ones follow by cost, then unpriced ones, and a model the request does not fit goes last. Another category keeps its order.
