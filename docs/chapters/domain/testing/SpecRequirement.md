# SpecRequirement

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/SpecRequirement.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/SpecRequirement.java).

## The type

A requirement this run wrote into a checkout's spec catalog, under the ask the catalog step recorded or as one of the technical design's: the checkout, its id, its title and its acceptance criteria in order. The scenarios cover each criterion, and the unit tests each requirement.

Public surface:

- `SpecRequirement(String repository, String id, String title, List<String> criteria)`

## Training

1. What is `SpecRequirement` responsible for?
2. How is a `SpecRequirement` constructed?
3. Which project types use `SpecRequirement`?

### Answers

1. A requirement this run wrote into a checkout's spec catalog, under the ask the catalog step recorded or as one of the technical design's: the checkout, its id, its title and its acceptance criteria in order.
2. `SpecRequirement(String repository, String id, String title, List<String> criteria)`
3. [ArchitectureReviewGuard](ArchitectureReviewGuard.md), [CheckoutDeliveryWork](../../adapter/agent/CheckoutDeliveryWork.md), [CheckoutSessions](../../adapter/agent/CheckoutSessions.md), [CheckoutTesting](../../adapter/agent/CheckoutTesting.md), [DeliveryBrief](../delivery/DeliveryBrief.md), [DeliveryChecks](../delivery/DeliveryChecks.md), [DeliverySessions](../readiness/DeliverySessions.md), [DeliverySteps](../../adapter/graph/DeliverySteps.md) and 8 more.
