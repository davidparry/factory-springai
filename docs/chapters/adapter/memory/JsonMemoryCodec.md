# JsonMemoryCodec

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/JsonMemoryCodec.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/JsonMemoryCodec.java).

## The type

Stores records as JSON and strings as they are, so a slice of plain text reads the same in a prompt as in a table browser. The type name is the simple class name.

Public surface:

- `JsonMemoryCodec(JsonMapper mapper)`
- `String typeOf(Class<?> type)`
- `String encode(Object value)`
- `<T> T decode(MemoryEntry entry, Class<T> type)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. The `JsonMemoryCodec` constructor takes `JsonMapper`.

## Training

1. What is `JsonMemoryCodec` responsible for?
2. Which methods does `JsonMemoryCodec` expose?
3. What does the test `aPayloadKeepsDeclarationOrderAndEnumNamesWhateverTheMapperDefaultsTo` cover?

### Answers

1. Stores records as JSON and strings as they are, so a slice of plain text reads the same in a prompt as in a table browser.
2. `typeOf`, `encode`, `decode`.
3. `aPayloadKeepsDeclarationOrderAndEnumNamesWhateverTheMapperDefaultsTo` in [factory-core/src/test/java/com/davidparry/factory/adapter/memory/JsonMemoryCodecTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/memory/JsonMemoryCodecTest.java) is the first test of `JsonMemoryCodec`. It exercises the behavior named by that method: a payload keeps declaration order and enum names whatever the mapper defaults to. Other tests in that file: `aReadinessVerdictRoundTrips`, `aRunStateIsStoredAsItsComponentsAlone`, `aRunStateStoredBeforeRunsCouldPublishReadsAsPublishingNowhereInParticular`, `aStatusWrittenInAnyCaseStillReads`, `textIsStoredAsItIs`, `decodingAsTheWrongTypeFailsWithoutQuotingThePayload`, `anUnreadablePayloadFailsWithoutQuotingIt`, `aValueJsonCannotRepresentFailsToEncode`.
