# SecurityReviewPolicy

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityReviewPolicy.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityReviewPolicy.java).

## The type

Whether this run accepts a critical security proposal as the first requirement without a person. Recorded when the run starts under assurance. A board without it auto-approves.

Public surface:

- `SecurityReviewPolicy(boolean autoApprove)`

## Training

1. What is `SecurityReviewPolicy` responsible for?
2. How is a `SecurityReviewPolicy` constructed?
3. Which project types use `SecurityReviewPolicy`?

### Answers

1. Whether this run accepts a critical security proposal as the first requirement without a person.
2. `SecurityReviewPolicy(boolean autoApprove)`
3. [Assurance](../../adapter/assurance/Assurance.md) and [AssuranceBoard](../../adapter/assurance/AssuranceBoard.md).
