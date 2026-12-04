# BoardEventPublisher

Package `com.davidparry.factory.adapter.events`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/events/BoardEventPublisher.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/events/BoardEventPublisher.java).

## The type

Publishes every object Embabel adds to a run's blackboard, encoded by `BoardEventCodec` and keyed by the run's work. A failed send is logged and counted, never thrown: Embabel delivers its events on the run's own thread, and a broker that is down must not stop the run.

Public surface:

- `void onProcessEvent(AgentProcessEvent event)`
- `void publish(BoardEvent event)`: Sends `event` keyed by its work, counting it as sent or failed; a failure is logged, never thrown.

Extended by [KafkaBoardEvents](../kafka/KafkaBoardEvents.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, MeterFilter, and ObservationRegistry. AppMeters names the factory's own meters and the only tag keys they may carry, MetricTagGuard keeps unbounded tags off them, and the Prometheus registry publishes them beside Embabel's embabel.* meters. The model services are built with the application's ObservationRegistry, so each chat call is also timed under Spring AI's own name. BoardEventPublisher uses `MeterRegistry` in this file.
- **SLF4J.** The logging API. Adapters log. The domain does not. BoardEventPublisher uses `Logger` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. BoardEventPublisher uses `JsonMapper` in this file.
- **Embabel events.** What Embabel tells its AgenticEventListeners about each process, on the process's own thread: a process waiting, completing, failing or being stopped, an object added to or bound on its blackboard, an action starting and finishing, and each model call with its reply or failure. PassEvents sends the notices and archives a completed run, BoardEventPublisher sends board events, FactoryMeters counts the factory's meters, ModelEvents cools down a failing model and adds up a call's spend, and ReplayRecorder records a pass for the improvement loop. In `BoardEventPublisher`: `ActionExecutionResultEvent`, `ActionExecutionStartEvent`, `AgentProcessEvent`, `ObjectAddedEvent` and `ObjectBoundEvent` in `onProcessEvent`; `AgenticEventListener`, which `BoardEventPublisher` implements; `ObjectBindingEvent` in `publish`; `AbstractAgentProcessEvent` in `onProcessEvent` and `publish`.

## Training

1. What is `BoardEventPublisher` responsible for?
2. Which methods does `BoardEventPublisher` expose?
3. What does the test `anObjectAddedOutsideAnActionIsSentUnderItsWorkAsTheRuns` cover?
4. Which Embabel pieces does `BoardEventPublisher` use, and where?

### Answers

1. Publishes every object Embabel adds to a run's blackboard, encoded by `BoardEventCodec` and keyed by the run's work.
2. `onProcessEvent`, `publish`.
3. `anObjectAddedOutsideAnActionIsSentUnderItsWorkAsTheRuns` in [factory-core/src/test/java/com/davidparry/factory/adapter/events/BoardEventPublisherTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/events/BoardEventPublisherTest.java) is the first test of `BoardEventPublisher`. It exercises the behavior named by that method: an object added outside an action is sent under its work as the runs. Other tests in that file: `anObjectAddedDuringAnActionNamesTheActionAndABoundOneItsName`, `anotherAgentsProcessesAndOtherEventsAreNotSent`, `anObjectThatDoesNotWriteAsJsonIsSentWithoutItsPayload`, `aFailedSendIsCountedAndTheRestStillGo`.
4. Embabel events: `ActionExecutionResultEvent`, `ActionExecutionStartEvent`, `AgentProcessEvent`, `ObjectAddedEvent` and `ObjectBoundEvent` in `onProcessEvent`; `AgenticEventListener`, which `BoardEventPublisher` implements; `ObjectBindingEvent` in `publish`; `AbstractAgentProcessEvent` in `onProcessEvent` and `publish`.
