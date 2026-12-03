# NoticeCodec

Package `com.davidparry.factory.adapter.messages`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/messages/NoticeCodec.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/messages/NoticeCodec.java).

## The type

The status payload: work, status and reason, and the request a run waiting for a person stops at. Prompt text is not a field, and a notice without a request has no request key.

Public surface:

- `NoticeCodec(JsonMapper json)`
- `String encode(StatusNotice notice)`
- `StatusNotice decode(String body)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson 2.** The Cosmos DB SDK's own JSON library. It sizes documents the way Cosmos DB will, so a document over Cosmos DB's limit is refused before it is sent. NoticeCodec uses `JsonInclude` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. The `NoticeCodec` constructor takes `JsonMapper`.

## Training

1. What is `NoticeCodec` responsible for?
2. Which methods does `NoticeCodec` expose?
3. What does the test `aNoticeSurvivesTheRoundTrip` cover?

### Answers

1. The status payload: work, status and reason, and the request a run waiting for a person stops at.
2. `encode`, `decode`.
3. `aNoticeSurvivesTheRoundTrip` in [factory-core/src/test/java/com/davidparry/factory/adapter/messages/NoticeCodecTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/messages/NoticeCodecTest.java) is the first test of `NoticeCodec`. It exercises the behavior named by that method: a notice survives the round trip. Other tests in that file: `aNoticeWithoutARequestHasNoRequestKeySoOlderReadersSeeTheSamePayload`, `aRunWaitingForAPersonCarriesItsRequest`, `aBodyThatIsNotANoticeIsRefused`.
