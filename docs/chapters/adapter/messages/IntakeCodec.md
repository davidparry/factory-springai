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

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. The `IntakeCodec` constructor takes `JsonMapper`.

## Training

1. What is `IntakeCodec` responsible for?
2. Which methods does `IntakeCodec` expose?
3. What does the test `aSentMessageIsPolledBackWhole` cover?

### Answers

1. The intake payload: an `IntakeMessage` as JSON.
2. `encode`, `decode`.
3. `aSentMessageIsPolledBackWhole` in [factory-core/src/test/java/com/davidparry/factory/adapter/messages/QueueRunIntakeTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/messages/QueueRunIntakeTest.java): A message sent as `IntakeCodec` JSON comes back whole from the next poll, and a second poll finds nothing.
