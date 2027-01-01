# SecurityReviewProperties

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/SecurityReviewProperties.java](../../../factory-core/src/main/java/com/davidparry/factory/config/SecurityReviewProperties.java).

## The type

`factory.assurance.security-review`: whether a critical fix proposal is accepted as the first requirement without a person. On unless set otherwise. The run auto-approves only when this and the `security.review` pack's `auto-approve` are both true.

Annotations: `@ConfigurationProperties("factory.assurance.security-review")`.

Public surface:

- `SecurityReviewProperties(Boolean autoApprove)`
- `boolean on()`: Whether Spring accepts a critical proposal without a person; true when the key is omitted.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. SecurityReviewProperties uses `ConfigurationProperties` in this file.

## Training

1. What is `SecurityReviewProperties` responsible for?
2. Which methods does `SecurityReviewProperties` expose?
3. Which project types use `SecurityReviewProperties`?

### Answers

1. `factory.assurance.security-review`: whether a critical fix proposal is accepted as the first requirement without a person.
2. `on`.
3. [AssuranceConfig](AssuranceConfig.md).
