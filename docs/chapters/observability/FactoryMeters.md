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
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. FactoryMeters implements `AgenticEventListener`.

## Training

1. What is `FactoryMeters` responsible for?
2. Which methods does `FactoryMeters` expose?
3. Which project types use `FactoryMeters`?

### Answers

1. The factory's own meters, from what its steps report and from the events Embabel publishes for each run: the screen, tries and guardrails, people's requests and decisions, objects added to a run's blackboard, and the status a run enters.
2. `screened`, `attempted`, `guardrailViolated`, `humanRequested`, `humanDecided`, `mcpCalled`, `onProcessEvent`.
3. [ObservabilityConfig](ObservabilityConfig.md).
