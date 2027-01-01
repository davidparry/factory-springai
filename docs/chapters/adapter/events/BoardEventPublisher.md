# BoardEventPublisher

Package `com.davidparry.factory.adapter.events`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/events/BoardEventPublisher.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/events/BoardEventPublisher.java).

## The type

Publishes every board change to one backend, keyed by work so a backend that orders by key keeps each work's events in order. A send that fails or times out is logged and counted, never thrown: the store has already accepted the write, and a publisher must not make it look refused. The run engine's checkpoints, each work's pass leases, the factory's index of pending evaluations, and the session directory are its own bookkeeping and are not published.

Public surface:

- `void onAppended(List<MemoryEntry> entries)`
- `void onHidden(MemoryEntry entry)`

Extended by [KafkaBoardEvents](../kafka/KafkaBoardEvents.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. BoardEventPublisher uses `MeterRegistry` in this file.
- **SLF4J.** The logging API. Adapters log. The domain does not. BoardEventPublisher uses `Logger` in this file.

## Training

1. What is `BoardEventPublisher` responsible for?
2. Which methods does `BoardEventPublisher` expose?
3. What does the test `eachAppendedEntryIsSentUnderItsWork` cover?

### Answers

1. Publishes every board change to one backend, keyed by work so a backend that orders by key keeps each work's events in order.
2. `onAppended`, `onHidden`.
3. `eachAppendedEntryIsSentUnderItsWork` in [factory-core/src/test/java/com/davidparry/factory/adapter/events/BoardEventPublisherTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/events/BoardEventPublisherTest.java) is the first test of `BoardEventPublisher`. It exercises the behavior named by that method: each appended entry is sent under its work. Other tests in that file: `thePayloadIsSentWhenTheSettingIsOn`, `aHiddenEntryIsSentAsAHide`, `theRunEnginesCheckpointsAreNotSent`, `theIndexOfWorksWaitingForAnswersIsNotSent`, `theSessionDirectoryIsNotSent`, `theTurnsOfWorksToRunAPassAreNotSent`, `aPassOwnerOnTheWorkBoardIsNotSent`, `aFailedSendIsCountedAndTheRestStillGo`.
