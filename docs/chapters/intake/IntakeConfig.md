# IntakeConfig

Package `com.davidparry.factory.intake`. Source: [factory-app/src/main/java/com/davidparry/factory/intake/IntakeConfig.java](../../../factory-app/src/main/java/com/davidparry/factory/intake/IntakeConfig.java).

## The type

What the intake endpoints need when `factory.intake.enabled` is true: the deliveries they have taken, kept on the board store so instances that share it share them, and, when messages stay in this process, a poller that drains the queue the endpoints fill. Any other messages backend already has its poller.

Annotations: `@Configuration(proxyBeanMethods = false)`, `@ConditionalOnBooleanProperty("factory.intake.enabled")`.

Beans:

- `SeenDeliveries seenDeliveries(MemoryStore memory)`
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

1. What the intake endpoints need when `factory.intake.enabled` is true: the deliveries they have taken, kept on the board store so instances that share it share them, and, when messages stay in this process, a poller that drains the queue the endpoints fill.
2. `seenDeliveries`, `localIntakePoller`.
3. `theIntakeIsOffUnlessEnabled` in [factory-app/src/test/java/com/davidparry/factory/intake/IntakeConfigTest.java](../../../factory-app/src/test/java/com/davidparry/factory/intake/IntakeConfigTest.java) is the first test of `IntakeConfig`. It exercises the behavior named by that method: the intake is off unless enabled. Other tests in that file: `anEnabledIntakeOnLocalMessagesDrainsTheQueueItFills`, `anotherMessagesBackendDrainsItsQueueWithItsOwnPoller`.
