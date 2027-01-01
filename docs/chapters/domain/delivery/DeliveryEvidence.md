# DeliveryEvidence

Package `com.davidparry.factory.domain.delivery`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/delivery/DeliveryEvidence.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/delivery/DeliveryEvidence.java).

## The type

The actual before/after content of the changed Java files and the checkout snapshot it left.

Public surface:

- `DeliveryEvidence(String fingerprint, List<Change> changes)`

Nested record `DeliveryEvidence.Change`: A file observed on disk, with no before image for a new file.

- `Change(String repository, String unit, String path, String before, String after, List<String> requirementIds)`

## Training

1. What is `DeliveryEvidence` responsible for?
2. How is a `DeliveryEvidence` constructed?
3. Which project types use `DeliveryEvidence`?

### Answers

1. The actual before/after content of the changed Java files and the checkout snapshot it left.
2. `DeliveryEvidence(String fingerprint, List<Change> changes)`
3. [CheckoutDeliveryWork](../../adapter/agent/CheckoutDeliveryWork.md), [CheckoutSessions](../../adapter/agent/CheckoutSessions.md), [DeliveryBrief](DeliveryBrief.md), [DeliveryChecks](DeliveryChecks.md), [DeliverySessions](../readiness/DeliverySessions.md), [DeliverySteps](../../adapter/graph/DeliverySteps.md) and [DevelopmentDraft](DevelopmentDraft.md).
