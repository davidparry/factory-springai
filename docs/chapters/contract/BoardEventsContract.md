# BoardEventsContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/BoardEventsContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/BoardEventsContract.java).

## The type

What every board-event publisher must do with an event: send it as `BoardEventCodec` JSON keyed by its work, keep each work's order, and never fail or hold up the run that caused it, counting each send as sent or failed. Which events a run produces, and whether they carry a payload, is the publisher's own, tested in core. Each publisher's test extends this class and supplies a publisher on a reachable backend, one on a backend that cannot be reached, and a reader of what they send, through the three abstract methods.

Package-private and protected members:

- `protected Duration WAIT = Duration.ofSeconds(20)`: How long a test waits for published events to be read back.
- `protected Duration SEND_LIMIT = Duration.ofSeconds(5)`: The longest an unreachable backend may hold up a run.
- `protected BoardEventCodec CODEC = new BoardEventCodec(JsonMapper.builder().build())`
- `protected abstract BoardEventPublisher newPublisher(MeterRegistry registry)`: A publisher on a reachable backend, counting into `registry`.
- `protected abstract BoardEventPublisher newUnreachablePublisher(MeterRegistry registry)`: A publisher whose backend cannot be reached, counting into `registry`.
- `protected abstract EventReader openReader()`: Starts reading what publishers send; only events sent after this call need to arrive.
- `protected static BoardEvent event(String work, long sequence, String payload)`

Nested interface `BoardEventsContract.EventReader`: A reader of published events, as the raw bodies a consumer receives.

- `List<String> poll()`: Bodies that arrived since the last poll, possibly none; the tests poll again until `WAIT` passes.

Tests every implementation runs:

- `anEventIsSentAsItsJson`: An event is sent as its json.
- `aWorksEventsArriveInTheOrderTheyWereSent`: A works events arrive in the order they were sent.
- `anUnreachableBackendNeitherFailsNorHoldsUpTheRun`: An unreachable backend neither fails nor holds up the run.

Run by [InMemoryBoardEventsTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryBoardEventsTest.java) in `factory-test-contracts` and [KafkaBoardEventsIT](../../../backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaBoardEventsIT.java) in `backends/factory-kafka`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, MeterFilter, and ObservationRegistry. AppMeters names the factory's own meters and the only tag keys they may carry, MetricTagGuard keeps unbounded tags off them, and the Prometheus registry publishes them beside Embabel's embabel.* meters. The model services are built with the application's ObservationRegistry, so each chat call is also timed under Spring AI's own name. BoardEventsContract uses `MeterRegistry` in this file.
- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. BoardEventsContract uses `Test` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. BoardEventsContract uses `JsonMapper` in this file.

## Training

1. What is `BoardEventsContract` responsible for?
2. Which tests does `BoardEventsContract` run against each implementation?
3. Which test classes run `BoardEventsContract`?

### Answers

1. What every board-event publisher must do with an event: send it as `BoardEventCodec` JSON keyed by its work, keep each work's order, and never fail or hold up the run that caused it, counting each send as sent or failed.
2. `anEventIsSentAsItsJson`, `aWorksEventsArriveInTheOrderTheyWereSent`, `anUnreachableBackendNeitherFailsNorHoldsUpTheRun`.
3. [InMemoryBoardEventsTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryBoardEventsTest.java) in `factory-test-contracts` and [KafkaBoardEventsIT](../../../backends/factory-kafka/src/integration/java/com/davidparry/factory/adapter/kafka/KafkaBoardEventsIT.java) in `backends/factory-kafka`. Each extends it and supplies its own subject.
