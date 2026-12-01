# ImprovementStore

Package `com.davidparry.factory.domain.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/improvement/ImprovementStore.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/improvement/ImprovementStore.java).

## The type

The replay of every pass and the judgments of the agents that took part. A pass is opened when a factory pass starts, turns are appended as they happen, and `finish` leaves it pending for a worker that does not run on the factory's thread. The row is the queue: a lost wake-up still leaves a pending pass to be leased.

Public surface:

- `static ImprovementStore none()`: A store that keeps nothing.
- `UUID open(WorkId work, Instant now)`: Opens a pass for `work` at `now` and returns its id.
- `void append(UUID passId, TurnDraft turn)`: Appends `turn` to `passId`, numbering it after the turns already stored.
- `List<ReplayTurn> turns(UUID passId)`: The turns of `passId`, in the order they were appended.
- `void finish(UUID passId, RunStatus status, String metrics)`: Marks `passId` pending with the factory `status` it stopped in and the metrics snapshot.
- `void discard(UUID passId)`: Drops `passId`.
- `Optional<LeasedPass> lease(Instant now, Duration hold)`: The oldest pending pass whose lease is free or ended before `now`, leased until `now` plus `hold`.
- `void release(UUID passId)`: Puts a leased pass back to pending so another worker can take it.
- `void saveJudgment(UUID passId, Judgment judgment)`: Stores `judgment` for `passId`, replacing an earlier judgment of the same agent, and appends it to the replay.
- `void replaceJudgment(UUID passId, Judgment judgment)`: Replaces the judgment `judgment` already stored for its agent.
- `List<Judgment> judgments(UUID passId)`: The judgments stored for `passId`, in the order they were saved.
- `boolean deleteSuggestion(UUID passId, String agent)`: Removes the suggestion `agent` made on `passId`, and the learning replay when that was the last suggestion.
- `List<Judgment> recent(AgentId agent, int limit)`: The newest judgments of `agent`, up to `limit`, newest first.
- `void markJudged(UUID passId)`: Marks `passId` judged so it is not leased again.
- `List<PassView> list()`: Every pass, oldest first.
- `Optional<PassView> get(UUID passId)`: The pass, or empty when `passId` is unknown.
- `int sweep(Instant olderThan)`: Deletes passes opened before `olderThan`, and their turns and judgments.

Nested class `ImprovementStore.NoOp`: Keeps nothing and leases nothing.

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

Implemented by [ImprovementStore.NoOp](ImprovementStore.md), [InMemoryImprovementStore](../../adapter/improvement/InMemoryImprovementStore.md) and [JdbcImprovementStore](../../adapter/jdbc/JdbcImprovementStore.md).

The shared test suite for implementations is [ImprovementStoreContract](../../contract/ImprovementStoreContract.md).

## Training

1. What is `ImprovementStore` responsible for?
2. Which methods does `ImprovementStore` expose?
3. What does the test `theStoreThatKeepsNothingRecordsNothingAndLeasesNothing` cover?

### Answers

1. The replay of every pass and the judgments of the agents that took part.
2. `none`, `open`, `append`, `turns`, `finish`, `discard`, `lease`, `release`, `saveJudgment`, `replaceJudgment`, `judgments`, `deleteSuggestion`, `recent`, `markJudged`, `list`, `get`, `sweep`.
3. `theStoreThatKeepsNothingRecordsNothingAndLeasesNothing` in [factory-core/src/test/java/com/davidparry/factory/domain/improvement/ImprovementStoreTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/improvement/ImprovementStoreTest.java) is the first test of `ImprovementStore`. It exercises the behavior named by that method: the store that keeps nothing records nothing and leases nothing.
