# IntakeMessage

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/IntakeMessage.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/IntakeMessage.java).

## The type

A start or a clarification answer delivered to one work. The text is requirements or an answer. The contexts are the memory contexts the work's run starts with; a run that already started keeps its own. The owner and risk tier are optional: a message that omits them leaves both unset, and the intake fills them from the deployment. `application` is the optional locator of the tree the technical design reads. `publishTo` names the contexts a start asks its run to add what it learned to; see `RunRequest.publishTo()`.

Public surface:

- `IntakeMessage(WorkId work, Kind kind, String text, List<String> contexts, String owner, RiskTier riskTier, String application, List<String> publishTo)`
- `IntakeMessage(WorkId work, Kind kind, String text, List<String> contexts)`: A message that names no owner, no risk tier and no application.
- `IntakeMessage(WorkId work, Kind kind, String text, List<String> contexts, String owner, RiskTier riskTier)`: A message that names no application.
- `IntakeMessage(WorkId work, Kind kind, String text, List<String> contexts, String owner, RiskTier riskTier, String application)`: A message that asks to publish nowhere in particular.

Nested enum `IntakeMessage.Kind`:

- `START`
- `ANSWER`

## Training

1. What is `IntakeMessage` responsible for?
2. How is a `IntakeMessage` constructed?
3. What does the test `anOwnerIsTrimmedAndABlankOneIsNone` cover?

### Answers

1. A start or a clarification answer delivered to one work.
2. `IntakeMessage(WorkId work, Kind kind, String text, List<String> contexts, String owner, RiskTier riskTier, String application, List<String> publishTo)`
3. `anOwnerIsTrimmedAndABlankOneIsNone` in [factory-core/src/test/java/com/davidparry/factory/domain/run/IntakeMessageTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/IntakeMessageTest.java) is the first test of `IntakeMessage`. It exercises the behavior named by that method: an owner is trimmed and a blank one is none. Other tests in that file: `missingTextAndContextsAreEmpty`, `aStartMayNameTheContextsToPublishTo`.
