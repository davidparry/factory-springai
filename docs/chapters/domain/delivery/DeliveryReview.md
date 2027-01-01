# DeliveryReview

Package `com.davidparry.factory.domain.delivery`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/delivery/DeliveryReview.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/delivery/DeliveryReview.java).

## The type

An independent judgment of the delivered change. No field in this reply can attest to a build.

Public surface:

- `DeliveryReview(boolean approved, List<Finding> findings, Assessment assessment)`
- `DeliveryReview(boolean approved, List<Finding> findings)`
- `DeliveryReview heldTo(int threshold)`: Code decides: an approval whose scores fall short is a rejection.

Nested record `DeliveryReview.Finding`: A requirement, actual changed file, specific test, and how the implementation meets or misses the requirement.

- `Finding(String repository, String requirementId, String path, String test, String explanation)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. DeliveryReview uses `JsonInclude` in this file.

## Training

1. What is `DeliveryReview` responsible for?
2. Which methods does `DeliveryReview` expose?
3. Which project types use `DeliveryReview`?

### Answers

1. An independent judgment of the delivered change.
2. `heldTo`.
3. [AgentConfig](../../config/AgentConfig.md), [DeliveryChecks](DeliveryChecks.md), [DeliveryRoute](../../adapter/graph/DeliveryRoute.md), [DeliverySteps](../../adapter/graph/DeliverySteps.md), [WorkAgent](../../a2a/WorkAgent.md) and [WorkflowView](../../adapter/graph/WorkflowView.md).
