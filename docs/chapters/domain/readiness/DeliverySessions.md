# DeliverySessions

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/DeliverySessions.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/DeliverySessions.java).

## The type

The production writes and the verification build a run makes in its checkouts. A run with no checkout applies nothing.

Public surface:

- `default DeliveryEvidence applyDelivery(BoardView board, DevelopmentDraft draft)`: Applies a production draft in the active journal and returns the observed changes and snapshot.
- `default TestRun verifyDelivery(BoardView board, ProjectFacts.Target target)`: Runs the unit's full verification build, not only its unit-test task.
- `default void markDelivered(BoardView board, List<SpecRequirement> requirements)`: Marks the supplied requirements implemented through their servers in the active journal.

Implemented by [SessionRepositories](SessionRepositories.md).

## Training

1. What is `DeliverySessions` responsible for?
2. Which methods does `DeliverySessions` expose?
3. Which classes implement `DeliverySessions`?

### Answers

1. The production writes and the verification build a run makes in its checkouts.
2. `applyDelivery`, `verifyDelivery`, `markDelivered`.
3. `SessionRepositories`.
