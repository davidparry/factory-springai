# ModelLimitsHealthIndicator

Package `com.davidparry.factory.adapter.llm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelLimitsHealthIndicator.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/llm/ModelLimitsHealthIndicator.java).

## The type

Reports the limits check as health: each category's default model, then every other model an agent may run on, with the status and detail of its check. It is out of service only when a category's default model is disabled.

Public surface:

- `ModelLimitsHealthIndicator(ModelLimitsVerifier verifier)`
- `Health health()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ModelLimitsHealthIndicator implements `HealthIndicator`.

## Training

1. What is `ModelLimitsHealthIndicator` responsible for?
2. Which methods does `ModelLimitsHealthIndicator` expose?
3. What does the test `healthIsOutOfServiceOnlyWhenARoleIsDisabled` cover?

### Answers

1. Reports the limits check as health: each category's default model, then every other model an agent may run on, with the status and detail of its check.
2. `health`.
3. `healthIsOutOfServiceOnlyWhenARoleIsDisabled` in [factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelLimitsVerifierTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/llm/ModelLimitsVerifierTest.java): `ModelLimitsHealthIndicator` reports each category's model and stays up until a category's default model is disabled, which takes it out of service.
