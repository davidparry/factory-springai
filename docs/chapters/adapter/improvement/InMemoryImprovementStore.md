# InMemoryImprovementStore

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/InMemoryImprovementStore.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/InMemoryImprovementStore.java).

## The type

The improvement store kept in this process. Two stores built on the same `State` see the same passes, which is how a second worker skips a pass the first still holds.

Public surface:

- `InMemoryImprovementStore()`
- `InMemoryImprovementStore(State state)`: A store that shares `state` with another.
- `State state()`: The passes this store keeps, shared with `InMemoryImprovementStore(State)`.
- `UUID open(WorkId work, Instant now)`
- `void append(UUID passId, TurnDraft turn)`
- `List<ReplayTurn> turns(UUID passId)`
- `void finish(UUID passId, RunStatus status, String metrics)`
- `void discard(UUID passId)`
- `Optional<LeasedPass> lease(Instant now, Duration hold)`
- `void release(UUID passId)`
- `void saveJudgment(UUID passId, Judgment judgment)`
- `void replaceJudgment(UUID passId, Judgment judgment)`
- `List<Judgment> judgments(UUID passId)`
- `boolean deleteSuggestion(UUID passId, String agent)`
- `List<Judgment> recent(AgentId agent, int limit)`
- `void markJudged(UUID passId)`
- `List<PassView> list()`
- `Optional<PassView> get(UUID passId)`
- `int sweep(Instant olderThan)`

Nested class `InMemoryImprovementStore.State`: The passes one or more stores share.

## Training

1. What is `InMemoryImprovementStore` responsible for?
2. Which methods does `InMemoryImprovementStore` expose?
3. Which suite tests `InMemoryImprovementStore`?

### Answers

1. The improvement store kept in this process.
2. `state`, `open`, `append`, `turns`, `finish`, `discard`, `lease`, `release`, `saveJudgment`, `replaceJudgment`, `judgments`, `deleteSuggestion`, `recent`, `markJudged`, `list`, `get`, `sweep`.
3. [factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryImprovementStoreTest.java](../../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryImprovementStoreTest.java) runs the 12 tests of [ImprovementStoreContract](../../contract/ImprovementStoreContract.md) against `InMemoryImprovementStore`.
