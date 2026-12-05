# NoticeCodec

Package `com.davidparry.factory.adapter.messages`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/messages/NoticeCodec.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/messages/NoticeCodec.java).

## The type

The status payload: work, status and reason, the request a run waiting for a person stops at, and the questions a run waiting for answers asks. Prompt text is not a field. A notice without a request has no request key, and one that asks nothing has no questions key, so it reads as it did before either existed.

Public surface:

- `NoticeCodec(JsonMapper json)`
- `String encode(StatusNotice notice)`
- `StatusNotice decode(String body)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson 2.** The Cosmos DB SDK's own JSON library. It sizes documents the way Cosmos DB will, so a batch over the limits is refused before it is sent. NoticeCodec uses `JsonInclude` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. The `NoticeCodec` constructor takes `JsonMapper`.

## Training

1. What is `NoticeCodec` responsible for?
2. Which methods does `NoticeCodec` expose?
3. What does the test `aNoticeSurvivesTheRoundTrip` cover?

### Answers

1. The status payload: work, status and reason, the request a run waiting for a person stops at, and the questions a run waiting for answers asks.
2. `encode`, `decode`.
3. `aNoticeSurvivesTheRoundTrip` in [factory-core/src/test/java/com/davidparry/factory/adapter/messages/NoticeCodecTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/messages/NoticeCodecTest.java) is the first test of `NoticeCodec`. It exercises the behavior named by that method: a notice survives the round trip. Other tests in that file: `aNoticeWithoutARequestHasNoRequestKeySoOlderReadersSeeTheSamePayload`, `aRunWaitingForAPersonCarriesItsRequest`, `aRunWaitingForAnswersCarriesItsQuestions`, `aNoticeWrittenBeforeQuestionsReadsAsAskingNone`, `aBodyThatIsNotANoticeIsRefused`.
