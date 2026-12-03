# ReplayRecorder

Package `com.davidparry.factory.adapter.improvement`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ReplayRecorder.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/improvement/ReplayRecorder.java).

## The type

Records each pass of a factory run for the improvement loop, from the events Embabel publishes: a pass opens on its first recorded turn, each model reply, tool call and screen decision is a turn, and the pass is left pending when the run waits, pauses or ends. A pass that recorded nothing is discarded. Only `factory-pass` processes are recorded, so the improvement agent's own calls can never queue another pass. Prompt text goes to the store, never the log.

Public surface:

- `ReplayRecorder(ImprovementStore store, ImprovementSignal signal, RunStates states, JsonMapper json, Clock clock, MeterRegistry meters, Set<String> agents)`
- `void onProcessEvent(AgentProcessEvent event)`
- `void called(String agent, String tool, String input, String raw, String shown)`
- `void heard(ScreenDecision decision)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, MeterFilter, and ObservationRegistry. AppMeters names the factory's own meters and the only tag keys they may carry, MetricTagGuard keeps unbounded tags off them, and the Prometheus registry publishes them beside Embabel's embabel.* meters. The model services are built with the application's ObservationRegistry, so each chat call is also timed under Spring AI's own name. The `ReplayRecorder` constructor takes `MeterRegistry`.
- **SLF4J.** The logging API. Adapters log. The domain does not. ReplayRecorder uses `Logger` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. The `ReplayRecorder` constructor takes `JsonMapper`.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. ReplayRecorder implements `AgenticEventListener`.

## Training

1. What is `ReplayRecorder` responsible for?
2. Which methods does `ReplayRecorder` expose?
3. What does the test `aPassThatPausesGetsStuckOrIsKilledIsLeftPendingForTheWorker` cover?

### Answers

1. Records each pass of a factory run for the improvement loop, from the events Embabel publishes: a pass opens on its first recorded turn, each model reply, tool call and screen decision is a turn, and the pass is left pending when the run waits, pauses or ends.
2. `onProcessEvent`, `called`, `heard`.
3. `aPassThatPausesGetsStuckOrIsKilledIsLeftPendingForTheWorker` in [factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ReplayRecorderTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/ReplayRecorderTest.java) is the first test of `ReplayRecorder`. It exercises the behavior named by that method: a pass that pauses gets stuck or is killed is left pending for the worker. Other tests in that file: `aModelReplyIsRecordedAsTextOrJsonOrElseAsItPrints`, `aTurnTheStoreRefusesIsDroppedAndAPassWithNoTurnsIsDiscarded`, `aPassTheStoreCannotFinishIsLoggedAndTheRunGoesOn`, `callsOutsideAFactoryPassAreNotRecorded`.
