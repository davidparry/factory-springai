# FactoryMeters

Package `com.davidparry.factory.observability`. Source: [factory-core/src/main/java/com/davidparry/factory/observability/FactoryMeters.java](../../../factory-core/src/main/java/com/davidparry/factory/observability/FactoryMeters.java).

## The type

The factory's own meters, from what its steps report and from the events Embabel publishes for each run: the screen, tries and guardrails, people's requests and decisions, objects added to a run's blackboard, and the status a run enters. Model calls, their tokens and cost, and tool calls are Embabel's meters (`embabel.llm.*`, `embabel.tool.*`). The step tag is an agent id, which comes from the packs and so stays bounded, or `run`.

Public surface:

- `FactoryMeters(MeterRegistry registry, RunStates states)`
- `void screened(String outcome, Duration took)`
- `void attempted(AgentId agent, String result, String reason)`
- `void guardrailViolated(String step, ReasonCode reason)`
- `void humanRequested(AgentId agent, String kind, String rule)`
- `void humanDecided(String kind, String outcome, Duration waited)`
- `void mcpCalled(String agent, String tool, String outcome)`
- `void onProcessEvent(AgentProcessEvent event)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, MeterFilter, and ObservationRegistry. AppMeters names the factory's own meters and the only tag keys they may carry, MetricTagGuard keeps unbounded tags off them, and the Prometheus registry publishes them beside Embabel's embabel.* meters. The model services are built with the application's ObservationRegistry, so each chat call is also timed under Spring AI's own name. The `FactoryMeters` constructor takes `MeterRegistry`.
- **Embabel events.** What Embabel tells its AgenticEventListeners about each process, on the process's own thread: a process waiting, completing, failing or being stopped, an object added to or bound on its blackboard, an action starting and finishing, and each model call with its reply or failure. PassEvents sends the notices and archives a completed run, BoardEventPublisher sends board events, FactoryMeters counts the factory's meters, ModelEvents cools down a failing model and adds up a call's spend, and ReplayRecorder records a pass for the improvement loop. In `FactoryMeters`: `AbstractAgentProcessEvent` in `onProcessEvent` and `status`; `AgentProcessCompletedEvent`, `AgentProcessEvent`, `AgentProcessFailedEvent`, `AgentProcessTerminatedEvent`, `AgentProcessWaitingEvent` and `ObjectAddedEvent` in `onProcessEvent`; `AgenticEventListener`, which `FactoryMeters` implements.
- **Embabel budgets and early termination.** What stops a process between actions. A Budget caps its actions, tokens and cost, 40, 600,000 and 20 US dollars for a run, as early-termination policies, and EarlyTerminationPolicy.firstOf adds PassLimits' two: the kill switch, and the run's deadline less the time it waited for people's decisions. A process one of them stops is TERMINATED with the EarlyTermination it gave, which RunStates turns into the run's reason; Usage is what the process spent. In `FactoryMeters`: `EarlyTermination` in `onProcessEvent`.

## Training

1. What is `FactoryMeters` responsible for?
2. Which methods does `FactoryMeters` expose?
3. Which project types use `FactoryMeters`?
4. Which Embabel pieces does `FactoryMeters` use, and where?

### Answers

1. The factory's own meters, from what its steps report and from the events Embabel publishes for each run: the screen, tries and guardrails, people's requests and decisions, objects added to a run's blackboard, and the status a run enters.
2. `screened`, `attempted`, `guardrailViolated`, `humanRequested`, `humanDecided`, `mcpCalled`, `onProcessEvent`.
3. [ObservabilityConfig](ObservabilityConfig.md).
4. Embabel events: `AbstractAgentProcessEvent` in `onProcessEvent` and `status`; `AgentProcessCompletedEvent`, `AgentProcessEvent`, `AgentProcessFailedEvent`, `AgentProcessTerminatedEvent`, `AgentProcessWaitingEvent` and `ObjectAddedEvent` in `onProcessEvent`; `AgenticEventListener`, which `FactoryMeters` implements. Embabel budgets and early termination: `EarlyTermination` in `onProcessEvent`.
