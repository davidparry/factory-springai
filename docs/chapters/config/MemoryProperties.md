# MemoryProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/MemoryProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/MemoryProperties.java).

## The type

`factory.memory`: the memory-context window, the long-term proposition settings, when board slices are compacted, and whether board events carry payloads. Which backend holds each part is chosen by `BackendSelection`, not here.

Annotations: `@ConfigurationProperties("factory.memory")`.

Public surface:

- `MemoryProperties(Context context, LongTerm longTerm, Compact compact, Events events)`
- `boolean includeEventPayload()`: Whether board events carry each entry's payload; off unless set, since payloads hold requirement text.

Nested record `MemoryProperties.Context`:

- `Context(Integer windowSize)`

Nested record `MemoryProperties.LongTerm`: Unset values take `LongTermSettings.defaults()`; see that record for each one.

- `LongTerm(Double admissionFloor, Double staleBelow, Double decisionDecay, Double answerImportance, Double decisionImportance, Integer searchLimit, Double similarQuestion, Integer consolidateAfter)`

Nested record `MemoryProperties.Events`:

- `Events(Boolean includePayload)`

Nested record `MemoryProperties.Compact`: Unset values take `CompactSettings.defaults()`; see that record for each one.

- `Compact(List<String> slices, Integer afterTokens, Integer keepTokens)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. MemoryProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `MemoryProperties` responsible for?
2. Which methods does `MemoryProperties` expose?
3. What does the test `eventPayloadsAreLeftOutUnlessTurnedOn` cover?

### Answers

1. `factory.memory`: the memory-context window, the long-term proposition settings, when board slices are compacted, and whether board events carry payloads.
2. `includeEventPayload`.
3. `eventPayloadsAreLeftOutUnlessTurnedOn` in [factory-core/src/test/java/com/davidparry/factory/config/MemoryPropertiesTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/MemoryPropertiesTest.java) is the first test of `MemoryProperties`. It exercises the behavior named by that method: event payloads are left out unless turned on. Other tests in that file: `unsetBlocksAndUnsetKeysTakeTheDefaults`, `setKeysAreKept`, `aSliceARunNeedsWholeCannotBeConfiguredForCompaction`.
