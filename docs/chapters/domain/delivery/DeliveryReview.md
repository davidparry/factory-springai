# DeliveryReview

Package `com.davidparry.factory.domain.delivery`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/delivery/DeliveryReview.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/delivery/DeliveryReview.java).

## The type

An independent judgment of the delivered change. No field in this reply can attest to a build.

Public surface:

- `DeliveryReview(boolean approved, List<Finding> findings)`

Nested record `DeliveryReview.Finding`: A requirement, actual changed file, specific test, and how the implementation meets or misses the requirement.

- `Finding(String repository, String requirementId, String path, String test, String explanation)`

## Training

1. What is `DeliveryReview` responsible for?
2. How is a `DeliveryReview` constructed?
3. Which project types use `DeliveryReview`?

### Answers

1. An independent judgment of the delivered change.
2. `DeliveryReview(boolean approved, List<Finding> findings)`
3. [AgentConfig](../../config/AgentConfig.md), [DeliveryChecks](DeliveryChecks.md), [DeliveryRoute](../../adapter/graph/DeliveryRoute.md), [DeliverySteps](../../adapter/graph/DeliverySteps.md), [WorkAgent](../../a2a/WorkAgent.md) and [WorkflowView](../../adapter/graph/WorkflowView.md).
