# BoardEvent

Package `com.davidparry.factory.adapter.events`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/events/BoardEvent.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/events/BoardEvent.java).

## The type

One board change as every publisher sends it: which work and entry changed, and who wrote it. The payload is there only when `factory.memory.events.include-payload` is on, because board payloads hold requirement text.

Public surface:

- `BoardEvent(Kind kind, String work, long sequence, String slice, String type, String producer, Instant recordedAt, String payload)`
- `static BoardEvent appended(MemoryEntry entry, boolean includePayload)`
- `static BoardEvent hidden(MemoryEntry entry)`: A hide changes no payload, so none is sent.
- `String toString()`: Leaves the payload out: it can be requirement text, which must not reach a log line.

Nested enum `BoardEvent.Kind`: Whether the entry was appended or hidden.

- `APPENDED`
- `HIDDEN`

## Training

1. What is `BoardEvent` responsible for?
2. Which methods does `BoardEvent` expose?
3. What does the test `anAppendedEntryNamesTheWorkEntryAndProducerButNotThePayload` cover?

### Answers

1. One board change as every publisher sends it: which work and entry changed, and who wrote it.
2. `appended`, `hidden`, `toString`.
3. `anAppendedEntryNamesTheWorkEntryAndProducerButNotThePayload` in [factory-core/src/test/java/com/davidparry/factory/adapter/events/BoardEventTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/events/BoardEventTest.java): An entry appended without asking for the payload becomes an `APPENDED` event with the entry's work, sequence, slice, type, producer and time, and no payload. Other tests in that file: `thePayloadIsCarriedOnlyWhenAskedFor`, `aHiddenEntryCarriesNoPayload`, `theTextFormLeavesThePayloadOut`, `everyFieldButThePayloadIsRequired`, `anEventSurvivesTheWireExactly`, `theWireFormatNamesEachField`, `aBodyThatIsNotABoardEventCannotBeRead`.
