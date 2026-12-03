# ConditionalOnBackend

Package `com.davidparry.factory.backend`. Source: [factory-core/src/main/java/com/davidparry/factory/backend/ConditionalOnBackend.java](../../../factory-core/src/main/java/com/davidparry/factory/backend/ConditionalOnBackend.java).

## The type

Builds a bean or reads a configuration only when a component uses one of the named backends. `!name` matches every backend but `name`, so core can pair `@ConditionalOnBackend(component = SPEND, value = "memory")` with `"!memory"` and build exactly one of the two. Without a component, any component using a named backend matches, which suits a module's auto-configuration class.

Annotations: `@Target({ ElementType.TYPE, ElementType.METHOD })`, `@Retention(RetentionPolicy.RUNTIME)`, `@Documented`, `@Conditional(OnBackendCondition.class)`.

Public surface:

- `String[] value()`: Backend names, or `!name` for any backend but that one; one match is enough.
- `BackendComponent[] component() default {}`: The components to check; empty means every component, and then negations are refused.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ConditionalOnBackend uses `Conditional` in this file.

## Training

1. What is `ConditionalOnBackend` responsible for?
2. Which elements does `ConditionalOnBackend` take?
3. Which project types use `ConditionalOnBackend`?

### Answers

1. Builds a bean or reads a configuration only when a component uses one of the named backends.
2. `value`, `component`.
3. [AwsAutoConfiguration](../adapter/aws/AwsAutoConfiguration.md), [CloudConfig](../config/CloudConfig.md), [CosmosMemoryAutoConfiguration](../adapter/azure/CosmosMemoryAutoConfiguration.md), [DynamoMemoryAutoConfiguration](../adapter/aws/DynamoMemoryAutoConfiguration.md), [GcpAutoConfiguration](../adapter/gcp/GcpAutoConfiguration.md), [ImprovementConfig](../config/ImprovementConfig.md), [JdbcMemoryAutoConfiguration](../adapter/jdbc/JdbcMemoryAutoConfiguration.md), [KafkaMessagingAutoConfiguration](../adapter/kafka/KafkaMessagingAutoConfiguration.md) and 9 more.
