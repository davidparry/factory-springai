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

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. The `BoardEventCodec` constructor takes `JsonMapper`.

## Training

1. What is `BoardEventCodec` responsible for?
2. Which methods does `BoardEventCodec` expose?
3. What does the test `anEventSurvivesTheWireExactly` cover?

### Answers

1. The JSON every board-event publisher sends, so a consumer reads one format whatever the backend.
2. `encode`, `decode`.
3. `anEventSurvivesTheWireExactly` in [factory-core/src/test/java/com/davidparry/factory/adapter/events/BoardEventTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/events/BoardEventTest.java): `BoardEventCodec` reads back an event equal to the one it wrote, payload included.
