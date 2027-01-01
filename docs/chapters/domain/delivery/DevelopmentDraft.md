# DevelopmentDraft

Package `com.davidparry.factory.domain.delivery`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/delivery/DevelopmentDraft.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/delivery/DevelopmentDraft.java).

## The type

The developer proposes Java source edits or explains one blocker. The journal's evidence is attached by the factory after applying the proposal, never accepted from the model.

Public surface:

- `DevelopmentDraft(List<Edit> edits, Blocker blocker, DeliveryEvidence evidence)`

Nested record `DevelopmentDraft.Edit`: A complete replacement or new Java file and the requirements it implements.

- `Edit(String repository, String unit, String path, String content, List<String> requirementIds)`

Nested record `DevelopmentDraft.Blocker`: The artifact that blocks delivery, with a precise reference and the change it needs.

- `Blocker(Target target, String repository, String ref, String feedback)`

Nested enum `DevelopmentDraft.Target`:

- `REQUIREMENT`
- `SCENARIO`
- `TEST`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. DevelopmentDraft uses `JsonProperty` in this file.

## Training

1. What is `DevelopmentDraft` responsible for?
2. How is a `DevelopmentDraft` constructed?
3. Which project types use `DevelopmentDraft`?

### Answers

1. The developer proposes Java source edits or explains one blocker.
2. `DevelopmentDraft(List<Edit> edits, Blocker blocker, DeliveryEvidence evidence)`
3. [AgentConfig](../../config/AgentConfig.md), [CheckoutDeliveryWork](../../adapter/agent/CheckoutDeliveryWork.md), [CheckoutSessions](../../adapter/agent/CheckoutSessions.md), [DeliveryChecks](DeliveryChecks.md), [DeliveryRoute](../../adapter/graph/DeliveryRoute.md), [DeliverySessions](../readiness/DeliverySessions.md), [DeliverySteps](../../adapter/graph/DeliverySteps.md), [FactoryRoute](../../adapter/graph/FactoryRoute.md) and 3 more.
