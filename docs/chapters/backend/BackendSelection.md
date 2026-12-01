# BackendSelection

Package `com.davidparry.factory.backend`. Source: [factory-core/src/main/java/com/davidparry/factory/backend/BackendSelection.java](../../../factory-core/src/main/java/com/davidparry/factory/backend/BackendSelection.java).

## The type

The backend each component uses, read from configuration in the order `BackendComponent` describes. Conditions, the startup check, the auto-configuration filter and `/actuator/info` all read it, so they cannot disagree about a setting.

Public surface:

- `static BackendSelection from(Environment environment)`
- `BackendChoice choice(BackendComponent component)`
- `List<BackendChoice> choices()`: Every component's choice, in `BackendComponent` order.
- `Set<String> inUse()`: Every backend some component uses.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. BackendSelection uses `Bindable` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. `BackendSelection.from` uses `Environment`.

## Training

1. What is `BackendSelection` responsible for?
2. Which methods does `BackendSelection` expose?
3. What does the test `withNothingSetEverythingStaysInThisProcess` cover?

### Answers

1. The backend each component uses, read from configuration in the order `BackendComponent` describes.
2. `from`, `choice`, `choices`, `inUse`.
3. `withNothingSetEverythingStaysInThisProcess` in [factory-core/src/test/java/com/davidparry/factory/backend/BackendSelectionTest.java](../../../factory-core/src/test/java/com/davidparry/factory/backend/BackendSelectionTest.java) is the first test of `BackendSelection`. It exercises the behavior named by that method: with nothing set everything stays in this process. Other tests in that file: `thePartKeyWinsOverTheSharedMemoryKey`, `messagesArchiveAndSecretsFallBackToTheCloud`, `namesAreTrimmedAndLowerCasedAndABlankKeyIsSkipped`, `eventsListEveryPublisherOnce`, `aChoiceMatchesItsBackendAndANegationMatchesTheRest`, `onlyEventsTakeAList`.
