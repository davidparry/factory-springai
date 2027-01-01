# FindingStore

Package `com.davidparry.factory.domain.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/improvement/FindingStore.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/improvement/FindingStore.java).

## The type

Every finding, kept on a board of its own, `WORK`, so it lasts wherever the board does. Each change appends the finding anew, and the newest entry of an id is its state.

Public surface:

- `WorkId WORK = new WorkId("factory-findings")`
- `MemoryId SLICE = new MemoryId("findings")`
- `FindingStore(MemoryStore memory, MemoryCodec codec)`
- `MemoryStore memory()`: The memory the findings are kept in, so a run's own board can be read from it.
- `MemoryCodec codec()`: The codec the findings are written with.
- `List<Finding> all()`: Every finding, the most urgent first.
- `Finding report(Finding finding)`: Keeps `finding`, or counts it again when it is already held.
- `Optional<Finding> move(String id, Finding.Status status)`: Moves the finding `id` to `status`; empty when there is none.
- `void reassess(String scope, String area, String source, List<Finding> found)`: `source` looked at `area` of `scope` again in `work` and found `found`.
- `void reassessAll(String scope, String source, List<Finding> found)`: As `reassess`, over every area `source` looked at in `scope`.

## Training

1. What is `FindingStore` responsible for?
2. Which methods does `FindingStore` expose?
3. What does the test `theSameFindingIsKeptOnceAndReopensAfterAFix` cover?

### Answers

1. Every finding, kept on a board of its own, `WORK`, so it lasts wherever the board does.
2. `memory`, `codec`, `all`, `report`, `move`, `reassess`, `reassessAll`.
3. `theSameFindingIsKeptOnceAndReopensAfterAFix` in [factory-core/src/test/java/com/davidparry/factory/domain/improvement/FindingStoreTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/improvement/FindingStoreTest.java) is the first test of `FindingStore`. It exercises the behavior named by that method: the same finding is kept once and reopens after a fix. Other tests in that file: `aFindingNoLongerMadeInTheSameScopeIsVerified`, `aFindingNoLongerMadeInTheSameAreaIsVerified`, `aConflictingWriteIsTriedAgain`, `laterPromptsSeeOpenFindingsOfTheirApplicationAndAgent`.
