# InMemoryTokenLedger

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/InMemoryTokenLedger.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/InMemoryTokenLedger.java).

## The type

The `TokenLedger` kept in this process, used when `factory.spend.backend` is `memory`, the default. It keeps every spend of the last month, per model and per agent on each model, so the rolling minute, day and month can be summed exactly. A spend of no tokens and no cost is not kept. Spends are expected in time order, as one clock records them.

Public surface:

- `void record(AgentId agent, String model, long tokens, long costMicros, Instant at)`
- `Spend spentSince(String model, Instant since)`
- `Spend spentSince(AgentId agent, String model, Instant since)`
- `int kept(String model)`: How many spends of `model` are kept, for every agent together.
- `int kept(AgentId agent, String model)`: How many spends of `agent` on `model` are kept.

## Training

1. What is `InMemoryTokenLedger` responsible for?
2. Which methods does `InMemoryTokenLedger` expose?
3. What does the test `sumsTheTokensAndCostEachModelSpentSinceAnInstant` cover?

### Answers

1. The `TokenLedger` kept in this process, used when `factory.spend.backend` is `memory`, the default.
2. `record`, `spentSince`, `kept`.
3. `sumsTheTokensAndCostEachModelSpentSinceAnInstant` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/InMemoryTokenLedgerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/InMemoryTokenLedgerTest.java) is the first test of `InMemoryTokenLedger`. It exercises the behavior named by that method: sums the tokens and cost each model spent since an instant. Other tests in that file: `keepsWhatEachAgentSpentOnEachModelAsWellAsTheModelsTotal`, `keepsAMonthAndNothingThatSpentNothing`, `aCallThatCostNothingStillCountsItsTokens`, `countsTheSpendsItKeepsPerModelAndPerAgentOnEachModel`.
