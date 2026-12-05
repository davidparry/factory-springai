# StoreTokenLedger

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/StoreTokenLedger.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/StoreTokenLedger.java).

## The type

A `TokenLedger` whose rows live in a `SpendStore`, so every instance that shares the store counts the same spend; it is the ledger for any `factory.spend.backend` but `memory`. Each spend is added under the model id and again under the agent and model, and zero spends are ignored, matching `InMemoryTokenLedger`.

Public surface:

- `StoreTokenLedger(SpendStore store)`
- `void record(AgentId agent, String model, long tokens, long costMicros, Instant at)`
- `Spend spentSince(String model, Instant since)`
- `Spend spentSince(AgentId agent, String model, Instant since)`

## Training

1. What is `StoreTokenLedger` responsible for?
2. Which methods does `StoreTokenLedger` expose?
3. What does the test `aSpendIsReadBackForTheModelAndTheAgent` cover?

### Answers

1. A `TokenLedger` whose rows live in a `SpendStore`, so every instance that shares the store counts the same spend; it is the ledger for any `factory.spend.backend` but `memory`.
2. `record`, `spentSince`.
3. `aSpendIsReadBackForTheModelAndTheAgent` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/StoreTokenLedgerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/StoreTokenLedgerTest.java): One spend adds a row for the model and a row for the agent on it, a zero spend adds none, and a read sums the rows the store returns under the key it asks for. Other tests in that file: `aSpendThatOnlyCostsIsKeptAndNothingNegativeIsAdded`.
