# IntakeMessage

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/IntakeMessage.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/IntakeMessage.java).

## The type

A start or a clarification answer delivered to one work. The text is requirements or an answer. The contexts are the memory contexts the work's run starts with; a run that already started keeps its own. The owner and risk tier are optional: a message that omits them leaves both unset, and the intake fills them from the deployment.

Public surface:

- `IntakeMessage(WorkId work, Kind kind, String text, List<String> contexts, String owner, RiskTier riskTier)`
- `IntakeMessage(WorkId work, Kind kind, String text, List<String> contexts)`: A message that names no owner and no risk tier.

Nested enum `IntakeMessage.Kind`:

- `START`
- `ANSWER`

## Training

1. What is `IntakeMessage` responsible for?
2. How is a `IntakeMessage` constructed?
3. Which project types use `IntakeMessage`?

### Answers

1. A start or a clarification answer delivered to one work.
2. `IntakeMessage(WorkId work, Kind kind, String text, List<String> contexts, String owner, RiskTier riskTier)`
3. [AlertmanagerPayload](../../intake/AlertmanagerPayload.md), [CloudEvent](../../intake/CloudEvent.md), [Delivery](../../intake/Delivery.md), [InMemoryRunIntake](../../adapter/messages/InMemoryRunIntake.md), [IntakeCodec](../../adapter/messages/IntakeCodec.md), [IntakePump](IntakePump.md), [QueueRunIntake](../../adapter/messages/QueueRunIntake.md), [RunController](../../admin/RunController.md) and 2 more.
