# IntakeConfig

Package `com.davidparry.factory.intake`. Source: [factory-app/src/main/java/com/davidparry/factory/intake/IntakeConfig.java](../../../factory-app/src/main/java/com/davidparry/factory/intake/IntakeConfig.java).

## The type

The HTTP inbox and its recovery poller run when `factory.intake.enabled` is true, independent of the messages backend. Local broker intake keeps its own poller when the endpoints are enabled; nonlocal broker intake already has a poller.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@ConditionalOnBooleanProperty("factory.intake.enabled")`.

Beans:

- `IntakeInbox intakeInbox(MemoryStore memory, MemoryCodec codec, IntakePump pump, PassLocks locks)`
- `IntakePoller httpIntakePoller(IntakeInbox inbox, Sleeper sleeper)`
- `IntakePoller localIntakePoller(IntakePump pump, Sleeper sleeper)` when `@ConditionalOnBackend(component = BackendComponent.MESSAGES, value = "local")`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. IntakeConfig uses `ConditionalOnBooleanProperty` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. IntakeConfig uses `Bean` in this file.

## Training

1. What is `IntakeConfig` responsible for?
2. Which beans does `IntakeConfig` define?
3. What does the test `theIntakeIsOffUnlessEnabled` cover?

### Answers

1. The HTTP inbox and its recovery poller run when `factory.intake.enabled` is true, independent of the messages backend.
2. `intakeInbox`, `httpIntakePoller`, `localIntakePoller`.
3. `theIntakeIsOffUnlessEnabled` in [factory-app/src/test/java/com/davidparry/factory/intake/IntakeConfigTest.java](../../../factory-app/src/test/java/com/davidparry/factory/intake/IntakeConfigTest.java) is the first test of `IntakeConfig`. It exercises the behavior named by that method: the intake is off unless enabled. Other tests in that file: `localBrokerIntakeStillHasItsOwnPoller`, `startupRecoversPendingHttpWorkEvenWithANonlocalMessagesBackend`.
