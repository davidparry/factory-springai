# IntakeCodec

Package `com.davidparry.factory.adapter.messages`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/messages/IntakeCodec.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/messages/IntakeCodec.java).

## The type

The intake payload: an `IntakeMessage` as JSON. Every messages backend carries this on the run queue and nothing else.

Public surface:

- `IntakeCodec(JsonMapper json)`
- `String encode(IntakeMessage message)`
- `IntakeMessage decode(String body)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. The `IntakeCodec` constructor takes `JsonMapper`.

## Training

1. What is `IntakeCodec` responsible for?
2. Which methods does `IntakeCodec` expose?
3. What does the test `aSentMessageIsPolledBackWhole` cover?

### Answers

1. The intake payload: an `IntakeMessage` as JSON.
2. `encode`, `decode`.
3. `aSentMessageIsPolledBackWhole` in [factory-core/src/test/java/com/davidparry/factory/adapter/messages/QueueRunIntakeTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/messages/QueueRunIntakeTest.java): A message sent as `IntakeCodec` JSON comes back whole from the next poll, and a second poll finds nothing.
