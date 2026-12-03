# BoardEventCodec

Package `com.davidparry.factory.adapter.events`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/events/BoardEventCodec.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/events/BoardEventCodec.java).

## The type

The JSON every board-event publisher sends, so a consumer reads one format whatever the backend.

Public surface:

- `BoardEventCodec(JsonMapper json)`
- `String encode(BoardEvent event)`
- `BoardEvent decode(String body)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. The `BoardEventCodec` constructor takes `JsonMapper`.

## Training

1. What is `BoardEventCodec` responsible for?
2. Which methods does `BoardEventCodec` expose?
3. What does the test `anEventSurvivesTheWireExactly` cover?

### Answers

1. The JSON every board-event publisher sends, so a consumer reads one format whatever the backend.
2. `encode`, `decode`.
3. `anEventSurvivesTheWireExactly` in [factory-core/src/test/java/com/davidparry/factory/adapter/events/BoardEventTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/events/BoardEventTest.java): `BoardEventCodec` reads back an event equal to the one it wrote, payload included.
