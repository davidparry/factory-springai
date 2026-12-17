# CloudEvent

Package `com.davidparry.factory.intake`. Source: [factory-app/src/main/java/com/davidparry/factory/intake/CloudEvent.java](../../../factory-app/src/main/java/com/davidparry/factory/intake/CloudEvent.java).

## The type

A CloudEvents 1.0 event, in structured JSON, that starts a run or answers one. Its type is `com.davidparry.factory.run.start` or `com.davidparry.factory.run.answer`, its subject is the work's id, and its data holds the text: the requirements, or the answer. A start's data may also name the run's memory contexts, owner, risk tier and the contexts to publish to, as `POST /api/runs` does. Events with the same source and id are the same event, as CloudEvents defines it, so those two are the delivery's key. Other attributes and extensions are read past.

Annotations: `@JsonIgnoreProperties(ignoreUnknown = true)`.

Public surface:

- `CloudEvent(String specversion, String id, String source, String type, String subject, Data data)`
- `String START = "com.davidparry.factory.run.start"`: The type of an event that starts a run.
- `String ANSWER = "com.davidparry.factory.run.answer"`: The type of an event that answers a run waiting for answers.
- `Delivery delivery()`: The start or answer this event delivers.

Nested record `CloudEvent.Data`: What an event carries.

- `Data(String text, List<String> contexts, String owner, String riskTier, List<String> publishTo)`
- `Data(String text, List<String> contexts, String owner, String riskTier)`: Data that asks to publish nowhere in particular.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. CloudEvent uses `JsonIgnoreProperties` in this file.

## Training

1. What is `CloudEvent` responsible for?
2. Which methods does `CloudEvent` expose?
3. What does the test `aStartNamesItsWorkTextContextsOwnerAndTierAndIsKeyedBySourceAndId` cover?

### Answers

1. A CloudEvents 1.0 event, in structured JSON, that starts a run or answers one.
2. `delivery`.
3. `aStartNamesItsWorkTextContextsOwnerAndTierAndIsKeyedBySourceAndId` in [factory-app/src/test/java/com/davidparry/factory/intake/CloudEventTest.java](../../../factory-app/src/test/java/com/davidparry/factory/intake/CloudEventTest.java) is the first test of `CloudEvent`. It exercises the behavior named by that method: a start names its work text contexts owner and tier and is keyed by source and id. Other tests in that file: `aStartMayNameTheContextsItsRunPublishesTo`, `anAnswerCarriesItsTextAlone`, `anEventWithoutDataOrATierIsABlankStartForTheDeploymentsOwnerAtLowRisk`, `anEventTheIntakeCannotTakeIsRefusedWithItsReason`.
