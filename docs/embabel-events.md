# What Embabel tells the factory

Embabel publishes an event for each thing that happens to a process:
- an object bound or added;
- an action started or ended;
- a model call answered or failed;
- the process waiting, completing, failing or being stopped.

The factory reacts to those events instead of calling hooks of its own from inside the steps. This lesson covers the events it uses, its five listeners, and why none of them may fail a run.

## A listener hears every process's events

A listener is an Embabel `AgenticEventListener`, whose `onProcessEvent` receives each `AgentProcessEvent`. Every listener the platform has hears every event of every process. So each one first checks that the event belongs to a process it cares about. [ReplayRecorder](chapters/adapter/improvement/ReplayRecorder.md), for one, reads only `factory-pass` processes.

Embabel delivers its events on the run's own thread. A listener that throws would break the run, and one that blocks would hold it up. So every factory listener catches and logs its own failures, and returns. A broker that is down never stops a pass.

## The events the factory uses

| Embabel event | When | Who listens, and what it does |
| --- | --- | --- |
| `ObjectBoundEvent` | the requirements are bound, just after the process is made | `BoardEventPublisher` publishes them under their binding's name |
| `ObjectAddedEvent` | an action's return value, or an `onResponse`, adds an object | `BoardEventPublisher` publishes it, naming the action that added it; `FactoryMeters` counts it on `app.ai.memory.write` |
| `ActionExecutionStartEvent`, `ActionExecutionResultEvent` | an action starts, and ends | `BoardEventPublisher` remembers which action is running |
| `LlmInvocationEvent` | a model call answered | `ModelEvents` adds its tokens and cost to the agent's spend |
| `LlmCallFailedEvent` | a model call failed | `ModelEvents` puts the model on cooldown when the failure says it cannot be used |
| `LlmResponseEvent` | a model replied | `ReplayRecorder` records the reply as a turn of the pass |
| `AgentProcessWaitingEvent` | the process waits | `PassEvents` publishes `waiting` with the request; `FactoryMeters` counts it on `app.ai.run.status`; `ReplayRecorder` leaves the pass pending |
| `AgentProcessCompletedEvent` | the process reached a goal | `PassEvents` promotes contexts, archives, learns and publishes; `FactoryMeters` counts the status |
| `AgentProcessFailedEvent`, `AgentProcessTerminatedEvent` | the process failed, or a policy stopped it | `FactoryMeters` counts the status |
| `EarlyTermination` | an early-termination policy stopped the process | `FactoryMeters` counts it as the run's guardrail on `app.ai.guardrail.violation` |
| `AgentProcessPausedEvent`, `AgentProcessStuckEvent`, `ProcessKilledEvent`, `AgentProcessFinishedEvent` | the process paused, got stuck, was killed or finished | `ReplayRecorder` closes the pass |

## The five listeners

[PassEvents](chapters/adapter/pass/PassEvents.md) is the factory's own reaction to a run.
- When the process waits, it publishes `waiting` with the person's request and its link.
- When the process completes with the design done, it first copies people's answers into the memory contexts (lesson 8), then archives the run, and leaves what the run learned in long-term memory last. A backend that fails there keeps the rest.
- It publishes `completed` and `escalated` outcomes. A failed one is not published.

All of these go through [RunNotice](chapters/domain/run/RunNotice.md), which keeps notices in the process by default, or publishes them to the messages backend's topic, `factory-run-status`.

[BoardEventPublisher](chapters/adapter/events/BoardEventPublisher.md) publishes every object a run adds, for each backend listed in `factory.memory.events.backends`. None is listed by default. `BoardEventCodec` encodes each event with the work, slice, type and producer. The payload holds requirement text, so it is left out unless `factory.memory.events.include-payload` is on. `KafkaBoardEvents` sends the events to one Kafka topic keyed by the work, so a work's events share a partition and arrive in the order they were sent. A failed send is logged and counted on `app.ai.memory.event` with its outcome, never thrown.

[FactoryMeters](chapters/observability/FactoryMeters.md) keeps the factory's own meters, under `app.ai.`. Model calls, their tokens and cost, and tool calls are Embabel's own meters, `embabel.llm.*` and `embabel.tool.*`, so the factory does not count them again.

[ModelEvents](chapters/adapter/llm/ModelEvents.md) is the reason a step's retry reaches another model (lesson 4).

`ReplayRecorder` records each pass for the improvement agent (lesson 9). The turns are model replies, tool calls and screen decisions. A pass is left pending when the run waits, pauses or ends. Tool calls and screen decisions reach it through the factory's own `ToolTrace` and `ScreenListener` rather than through Embabel's events. Only `factory-pass` is recorded, so the improvement agent's own model calls can never queue another pass.

## REQ-1's events, in order

1. `ObjectBoundEvent` for the requirements, which is `REQ-1`'s first board event. `EmbabelRuns` binds them itself just after making the process, because the platform binds `createAgentProcess`' own bindings without an event.
2. `ObjectAddedEvent`s for `RunStart`, `RunGovernance` and what each memory context brings in.
3. `ActionExecutionStartEvent` for `begin`, then `ObjectAddedEvent` for `Screening(1)`.
4. The screen's decision, which `ReplayRecorder` hears through `ScreenListener`.
5. Readiness's model call, with its `LlmResponseEvent` and `LlmInvocationEvent`, then `ObjectAddedEvent`s for the `StepAttempt`, the `ReadinessVerdict` and the next stage.
6. Each design step in the same way, with the tool calls between them.
7. `AgentProcessCompletedEvent` once `Done.complete` reaches the goal: `PassEvents` promotes the contexts, archives the run, learns, and publishes `completed`, and `ReplayRecorder` closes the pass.

## What you see

The run-status topic carries `waiting`, `completed` and `escalated`. A board topic, once a backend is listed, carries an event for each object a run adds, in order, for each work. The meters `app.ai.run.status`, `app.ai.memory.write` and `app.ai.memory.event` count statuses, writes and sends, beside Embabel's `embabel.llm.*` and `embabel.tool.*`. The [observability](chapters/files/features/observability-feature.md) feature specifies them.

## Training

1. Why does no factory listener throw?
2. Which events does `PassEvents` act on, and what does it do on each?
3. Why are the improvement agent's own model calls not recorded as a pass?

### Answers

1. Embabel delivers events on the run's own thread, so a listener that threw would break the run. Each listener catches and logs its failure instead.
2. `AgentProcessWaitingEvent`, on which it publishes `waiting` with the request. `AgentProcessCompletedEvent`, on which it promotes contexts, archives the run and learns, for a completed run, and publishes `completed` or `escalated`.
3. `ReplayRecorder` records only `factory-pass` processes. The improvement agent's process is `factory-improvement`, so its calls never queue another pass to judge.

## Exercise

`factory.memory.events.backends` lists `kafka`, and the Kafka broker is down for the whole of `REQ-1`'s pass. Decide what happens to the run, and what is lost.

### Answer

The run is not affected. Embabel delivers each `ObjectAddedEvent` on the run's thread, `KafkaBoardEvents`' send fails, and `BoardEventPublisher` logs it, counts it on `app.ai.memory.event` with its outcome, and returns. The pass completes, and `PassEvents` archives it and learns as usual.

What is lost is the board topic's events for `REQ-1`'s objects. The objects themselves are on the blackboard, which Embabel writes to the snapshot store when the run finishes, so the admin work page still shows them. When the messages backend is Kafka as well, the `completed` notice fails the same way: `PassEvents` logs it, and the run is still complete.
