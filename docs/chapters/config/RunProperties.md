# RunProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/RunProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/RunProperties.java).

## The type

`factory.runs`: when a run stops, and how each step retries. The token, action and dollar limits are the run's Embabel `Budget`; the duration is a policy of the factory's own, because a run's waits for people do not count against it. `factory.runs.retry` is the Embabel action retry every step's action reads: `max-attempts`, `backoff-millis`, `backoff-multiplier` and `backoff-max-interval`.

Annotations: `@ConfigurationProperties("factory.runs")`.

Public surface:

- `RunProperties(Integer maxTokens, Integer maxActions, Double maxCost, Duration maxDuration, Integer maxClarificationRounds, Retry retry)`

Nested record `RunProperties.Retry`: Embabel's action retry for every step, which a failed try's exception goes through.

- `Retry(Integer maxAttempts, Long backoffMillis, Double backoffMultiplier, Long backoffMaxInterval)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. RunProperties uses `ConfigurationProperties` in this file.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. RunProperties uses `Budget` in this file.

## Training

1. What is `RunProperties` responsible for?
2. How is a `RunProperties` constructed?
3. What does the test `aPassCanFinishBothSpecFixRounds` cover?

### Answers

1. `factory.runs`: when a run stops, and how each step retries.
2. `RunProperties(Integer maxTokens, Integer maxActions, Double maxCost, Duration maxDuration, Integer maxClarificationRounds, Retry retry)`
3. `aPassCanFinishBothSpecFixRounds` in [factory-app/src/test/java/com/davidparry/factory/config/ConfiguredSpendLimitsTest.java](../../../factory-app/src/test/java/com/davidparry/factory/config/ConfiguredSpendLimitsTest.java): `factory.runs` in `application.yml`, bound to `RunProperties`, gives a pass 40 actions, 600000 tokens, $20 and 30 minutes, the same limits `RunProperties` defaults to.
