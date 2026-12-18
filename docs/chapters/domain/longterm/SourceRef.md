# SourceRef

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/SourceRef.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/SourceRef.java).

## The type

The board entry a proposition was drawn from, and the origin group it shares with other entries. Entries of one group are not independent evidence of each other, such as two verdicts the same agent gave on the same work. Unless a group is named, each entry is its own, `work#sequence`.

Public surface:

- `SourceRef(WorkId work, long sequence, String originGroup)`
- `SourceRef(WorkId work, long sequence)`
- `boolean ownGroup()`: Whether this entry is its own origin group rather than one it was given.

## Training

1. What is `SourceRef` responsible for?
2. Which methods does `SourceRef` expose?
3. Which project types use `SourceRef`?

### Answers

1. The board entry a proposition was drawn from, and the origin group it shares with other entries.
2. `ownGroup`.
3. [AnswerProposer](AnswerProposer.md), [ArchitectureMemory](../../adapter/readiness/ArchitectureMemory.md), [ConsolidationPass](ConsolidationPass.md), [DecisionProposer](../readiness/DecisionProposer.md), [JdbcPropositionRepository](../../adapter/jdbc/JdbcPropositionRepository.md), [MemoryDocuments](../../adapter/memory/MemoryDocuments.md), [ObsidianNotes](../../adapter/obsidian/ObsidianNotes.md), [ProjectMemory](../../adapter/readiness/ProjectMemory.md) and 5 more.
