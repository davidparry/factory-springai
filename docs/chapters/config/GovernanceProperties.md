# GovernanceProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/GovernanceProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/GovernanceProperties.java).

## The type

`factory.governance`: the person accountable for this deployment, and whether the `KillSwitch` starts engaged.

Annotations: `@ConfigurationProperties("factory.governance")`.

Public surface:

- `GovernanceProperties(String owner, Boolean killSwitch)`
- `boolean killSwitchEngaged()`: Whether the process starts with the kill switch engaged.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. GovernanceProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `GovernanceProperties` responsible for?
2. Which methods does `GovernanceProperties` expose?
3. What does the test `theOwnerIsTrimmedAndTheSwitchStartsOffUnlessSet` cover?

### Answers

1. `factory.governance`: the person accountable for this deployment, and whether the `KillSwitch` starts engaged.
2. `killSwitchEngaged`.
3. `theOwnerIsTrimmedAndTheSwitchStartsOffUnlessSet` in [factory-core/src/test/java/com/davidparry/factory/config/GovernancePropertiesTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/GovernancePropertiesTest.java) is the first test of `GovernanceProperties`. It exercises the behavior named by that method: the owner is trimmed and the switch starts off unless set.
