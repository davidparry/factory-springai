# ReadinessCanary

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/ReadinessCanary.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/ReadinessCanary.java).

## The type

Replays the golden readiness cases, and each one that names acceptance criteria renumbered, through readiness on one model at a time, on a board of its own that nothing archives. It checks a model the first time the factory calls it, when the model's profile changes, and when its guardrail refusals spike, and it checks each of readiness's models while the factory is idle. Checks stop for the UTC day once their calls have spent `CanarySettings.dailyTokens()`, and a model already cooling down is not checked.

Public surface:

- `String PASSED = "passed"`
- `String FAILED = "failed"`
- `String ERROR = "error"`
- `String SKIPPED = "skipped"`
- `ReadinessCanary(PackAgentFactory factory, GuardedChatClientFactory chatClients, AgentSpec<RequirementsDocument, ReadinessVerdict> spec, List<GoldenCase> golden, ModelHealth health, CanarySignals signals, MeterRegistry registry, Clock clock, CanarySettings settings, boolean enabled)`: The canary of `spec`, readiness, on each model `chatClients` gives it, built by `factory`.
- `int tick(Instant now)`: Checks each of readiness's models that has a reason to be checked at `now`; returns how many.
- `void start()`
- `void stop()`
- `boolean isRunning()`
- `boolean isAutoStartup()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. The `ReadinessCanary` constructor takes `MeterRegistry`.
- **SLF4J.** The logging API. Adapters log. The domain does not. ReadinessCanary uses `Logger` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ReadinessCanary implements `SmartLifecycle`.

## Training

1. What is `ReadinessCanary` responsible for?
2. Which methods does `ReadinessCanary` expose?
3. What does the test `theGoldenCasesAreReplayedWithTheirIdsMovedWhereTheyNameAny` cover?

### Answers

1. Replays the golden readiness cases, and each one that names acceptance criteria renumbered, through readiness on one model at a time, on a board of its own that nothing archives.
2. `tick`, `start`, `stop`, `isRunning`, `isAutoStartup`.
3. `theGoldenCasesAreReplayedWithTheirIdsMovedWhereTheyNameAny` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/ReadinessCanaryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/ReadinessCanaryTest.java) is the first test of `ReadinessCanary`. It exercises the behavior named by that method: the golden cases are replayed with their ids moved where they name any. Other tests in that file: `aModelIsCheckedTheFirstTimeTheFactoryCallsItOnABoardOfItsOwn`, `aVerdictThatMissesACaseTakesTheModelOutOfRoutingUntilACheckPassesIt`, `aRefusedReplyFailsTheCheckButAnyOtherFailureIsAnError`, `aCoolingModelIsSkippedAndTheDailyTokensStopTheChecksUntilTheNextDay`, `aModelWhoseProfileChangesIsCheckedAgain`, `aSpikeOfRefusalsOnAModelHasItChecked`, `anIdleFactoryHasEachModelCheckedOnceEachIdlePeriod`, `itsThreadChecksUntilStoppedAndOutlastsAModelListThatFails`, `aStopThatACheckSwallowsStillEndsTheThread`, `aCanaryThatIsOffDoesNotStart`.
