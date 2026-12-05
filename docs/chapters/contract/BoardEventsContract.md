# BoardEventsContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/BoardEventsContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/BoardEventsContract.java).

## The type

What every board-event publisher must do: events are `BoardEventCodec` JSON keyed by work, leave the payload out unless asked and always for a hidden entry, keep each work's order, and never fail or hold up the write that caused them, counting each send as sent or failed. Each publisher's test extends this class and supplies a publisher on a reachable backend, one on a backend that cannot be reached, and a reader of what they send, through the three abstract methods.

Package-private and protected members:

- `protected Duration WAIT = Duration.ofSeconds(20)`: How long a test waits for published events to be read back.
- `protected Duration SEND_LIMIT = Duration.ofSeconds(5)`: The longest an unreachable backend may hold up a write.
- `protected BoardEventCodec CODEC = new BoardEventCodec(JsonMapper.builder().build())`
- `protected abstract MemoryListener newPublisher(boolean includePayload, MeterRegistry registry)`: A publisher on a reachable backend, counting into `registry`.
- `protected abstract MemoryListener newUnreachablePublisher(MeterRegistry registry)`: A publisher whose backend cannot be reached, counting into `registry`.
- `protected abstract EventReader openReader()`: Starts reading what publishers send; only events sent after this call need to arrive.
- `protected static MemoryEntry entry(WorkId work, long sequence)`

Nested interface `BoardEventsContract.EventReader`: A reader of published events, as the raw bodies a consumer receives.

- `List<String> poll()`: Bodies that arrived since the last poll, possibly none; the tests poll again until `WAIT` passes.

Tests every implementation runs:

- `appendedEntriesArePublishedWithoutTheirPayload`: Appended entries are published without their payload.
- `thePayloadIsSentOnlyWhenAskedFor`: The payload is sent only when asked for.
- `aHiddenEntryIsPublishedWithoutAPayload`: A hidden entry is published without a payload.
- `aWorksEventsArriveInTheOrderTheyWereWritten`: A works events arrive in the order they were written.
- `anUnreachableBackendNeitherFailsNorHoldsUpTheWrite`: An unreachable backend neither fails nor holds up the write.

Run by [InMemoryBoardEventsTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryBoardEventsTest.java) in `factory-test-contracts` and [KafkaBoardEventsIT](../../../backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaBoardEventsIT.java) in `backends/factory-kafka`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. BoardEventsContract uses `MeterRegistry` in this file.
- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. BoardEventsContract uses `Test` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. BoardEventsContract uses `JsonMapper` in this file.

## Training

1. What is `BoardEventsContract` responsible for?
2. Which tests does `BoardEventsContract` run against each implementation?
3. Which test classes run `BoardEventsContract`?

### Answers

1. What every board-event publisher must do: events are `BoardEventCodec` JSON keyed by work, leave the payload out unless asked and always for a hidden entry, keep each work's order, and never fail or hold up the write that caused them, counting each send as sent or failed.
2. `appendedEntriesArePublishedWithoutTheirPayload`, `thePayloadIsSentOnlyWhenAskedFor`, `aHiddenEntryIsPublishedWithoutAPayload`, `aWorksEventsArriveInTheOrderTheyWereWritten`, `anUnreachableBackendNeitherFailsNorHoldsUpTheWrite`.
3. [InMemoryBoardEventsTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryBoardEventsTest.java) in `factory-test-contracts` and [KafkaBoardEventsIT](../../../backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaBoardEventsIT.java) in `backends/factory-kafka`. Each extends it and supplies its own subject.
