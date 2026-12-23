# RequirementRevision

Package `com.davidparry.factory.domain.delivery`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/delivery/RequirementRevision.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/delivery/RequirementRevision.java).

## The type

A person's correction written to the catalog; prior design and test evidence predates it.

Public surface:

- `RequirementRevision(String request, String repository, String requirementId, List<String> criteria)`
- `String CRITERIA_REQUIRED`
- `static List<String> replacementCriteria(String note)`: A free-form note is not a catalog correction; every nonblank line must be a criterion.
- `String instruction()`

## Training

1. What is `RequirementRevision` responsible for?
2. Which methods does `RequirementRevision` expose?
3. Which project types use `RequirementRevision`?

### Answers

1. A person's correction written to the catalog; prior design and test evidence predates it.
2. `replacementCriteria`, `instruction`.
3. [AnswerReader](../../adapter/human/AnswerReader.md), [CheckoutSessions](../../adapter/agent/CheckoutSessions.md), [DeliverySteps](../../adapter/graph/DeliverySteps.md), [RunBoard](../run/RunBoard.md) and [SessionRepositories](../readiness/SessionRepositories.md).
