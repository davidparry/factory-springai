# PropositionStatus

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/PropositionStatus.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/PropositionStatus.java).

## The type

Where a proposition stands. Nothing is deleted: a proposition only leaves `ACTIVE`.

Public surface:

- `ACTIVE`: Current knowledge; a query sees only these unless it asks for other statuses.
- `SUPERSEDED`: A newer proposition about the same subject replaced it.
- `CONTRADICTED`: A newer proposition of the same type gave a different answer to a similar question.
- `STALE`: Its confidence decayed below the sweep's floor.
- `CONTESTED`: It disagrees with the active proposition on its subject, which has more authority, so it is kept beside that one for a person to settle instead of replacing it.
- `REVOKED`: Withdrawn: what it was drawn from turned out wrong or was taken back.

## Training

1. What is `PropositionStatus` responsible for?
2. Which values does `PropositionStatus` have?
3. Which project types use `PropositionStatus`?

### Answers

1. Where a proposition stands.
2. `ACTIVE`, `SUPERSEDED`, `CONTRADICTED`, `STALE`, `CONTESTED`, `REVOKED`.
3. [AdminController](../../admin/AdminController.md), [ArchitectureMemory](../../adapter/readiness/ArchitectureMemory.md), [ConsolidationPass](ConsolidationPass.md), [CosmosPropositionRepository](../../adapter/azure/CosmosPropositionRepository.md), [DynamoPropositionRepository](../../adapter/aws/DynamoPropositionRepository.md), [FactAdmissionPolicy](FactAdmissionPolicy.md), [FactCandidates](../agent/FactCandidates.md), [GateAdmissionPolicy](GateAdmissionPolicy.md) and 13 more.
