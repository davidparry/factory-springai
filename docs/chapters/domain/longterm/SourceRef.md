# SourceRef

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/SourceRef.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/SourceRef.java).

## The type

The board entry a proposition was drawn from.

Public surface:

- `SourceRef(WorkId work, long sequence)`

## Training

1. What is `SourceRef` responsible for?
2. How is a `SourceRef` constructed?
3. Which project types use `SourceRef`?

### Answers

1. The board entry a proposition was drawn from.
2. `SourceRef(WorkId work, long sequence)`
3. [AnswerProposer](AnswerProposer.md), [ConsolidationPass](ConsolidationPass.md), [DecisionProposer](../readiness/DecisionProposer.md), [JdbcPropositionRepository](../../adapter/jdbc/JdbcPropositionRepository.md), [MemoryDocuments](../../adapter/memory/MemoryDocuments.md), [ObsidianNotes](../../adapter/obsidian/ObsidianNotes.md), [Proposition](Proposition.md), [PropositionRepositoryContract](../../contract/PropositionRepositoryContract.md) and 1 more.
