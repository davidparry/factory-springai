# BoardEvent

Package `com.davidparry.factory.adapter.events`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/events/BoardEvent.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/events/BoardEvent.java).

## The type

One object added to a run's Embabel blackboard, as every publisher sends it: which work it was added to, what it is, and which action added it. The payload is there only when `factory.memory.events.include-payload` is on, because blackboard objects hold requirement text.

Public surface:

- `BoardEvent(Kind kind, String work, long sequence, String slice, String type, String producer, Instant recordedAt, String payload)`
- `String toString()`

Nested enum `BoardEvent.Kind`: What happened to the object.

- `APPENDED`

## Training

1. What is `BoardEvent` responsible for?
2. Which methods does `BoardEvent` expose?
3. What does the test `anEventSurvivesTheWireExactly` cover?

### Answers

1. One object added to a run's Embabel blackboard, as every publisher sends it: which work it was added to, what it is, and which action added it.
2. `toString`.
3. `anEventSurvivesTheWireExactly` in [factory-core/src/test/java/com/davidparry/factory/adapter/events/BoardEventTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/events/BoardEventTest.java): `BoardEventCodec` reads back an event equal to the one it wrote, payload included. Other tests in that file: `theTextFormLeavesThePayloadOut`, `everyFieldButThePayloadIsRequired`, `theWireFormatNamesEachField`, `aBodyThatIsNotABoardEventCannotBeRead`.
