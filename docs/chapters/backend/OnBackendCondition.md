# OnBackendCondition

Package `com.davidparry.factory.backend`. Source: [factory-core/src/main/java/com/davidparry/factory/backend/OnBackendCondition.java](../../../factory-core/src/main/java/com/davidparry/factory/backend/OnBackendCondition.java).

## The type

Evaluates `ConditionalOnBackend` against the `BackendSelection`.

Public surface:

- `ConditionOutcome getMatchOutcome(ConditionContext context, AnnotatedTypeMetadata metadata)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. OnBackendCondition extends `SpringBootCondition`.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. `OnBackendCondition.getMatchOutcome` uses `ConditionContext`.

## Training

1. What is `OnBackendCondition` responsible for?
2. Which methods does `OnBackendCondition` expose?
3. What does the test `aBeanIsBuiltOnlyForTheBackendItsComponentUses` cover?

### Answers

1. Evaluates `ConditionalOnBackend` against the `BackendSelection`.
2. `getMatchOutcome`.
3. `aBeanIsBuiltOnlyForTheBackendItsComponentUses` in [factory-core/src/test/java/com/davidparry/factory/backend/OnBackendConditionTest.java](../../../factory-core/src/test/java/com/davidparry/factory/backend/OnBackendConditionTest.java) is the first test of `OnBackendCondition`. It exercises the behavior named by that method: a bean is built only for the backend its component uses. Other tests in that file: `withoutAComponentAnyComponentUsingTheBackendMatches`, `severalComponentsMatchWhenAnyUsesTheBackend`, `eventsMatchEveryListedPublisher`, `aNegationWithoutAComponentFailsStartup`.
