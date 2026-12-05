# MeteredMemoryListener

Package `com.davidparry.factory.observability`. Source: [factory-core/src/main/java/com/davidparry/factory/observability/MeteredMemoryListener.java](../../../factory-core/src/main/java/com/davidparry/factory/observability/MeteredMemoryListener.java).

## The type

Counts board writes by step and outcome, one count per append, hide or refused write.

Public surface:

- `MeteredMemoryListener(MeterRegistry registry)`
- `void onAppended(List<MemoryEntry> entries)`
- `void onHidden(MemoryEntry entry)`
- `void onConflict(MemoryConflictException conflict)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. The `MeteredMemoryListener` constructor takes `MeterRegistry`.

## Training

1. What is `MeteredMemoryListener` responsible for?
2. Which methods does `MeteredMemoryListener` expose?
3. What does the test `anAgentsAppendsAreCountedUnderItsIdOncePerWrite` cover?

### Answers

1. Counts board writes by step and outcome, one count per append, hide or refused write.
2. `onAppended`, `onHidden`, `onConflict`.
3. `anAgentsAppendsAreCountedUnderItsIdOncePerWrite` in [factory-core/src/test/java/com/davidparry/factory/observability/MeteredMemoryListenerTest.java](../../../factory-core/src/test/java/com/davidparry/factory/observability/MeteredMemoryListenerTest.java) is the first test of `MeteredMemoryListener`. It exercises the behavior named by that method: an agents appends are counted under its id once per write. Other tests in that file: `aWriteOfNothingIsNotCounted`, `otherWritersAreCountedByKindBecauseTheirNamesAreOpenEnded`, `hidesAndRefusedWritesHaveTheirOwnOutcomes`, `memoryMetersCarryOnlyLowCardinalityTags`.
