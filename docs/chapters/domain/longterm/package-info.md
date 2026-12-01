# package-info

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/package-info.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/package-info.java).

## The type

Long-term memory: propositions that outlive a run, each scoped to a memory context, after DICE's propose, gate and persist pipeline. A `Proposer` reads a completed run's board, `AdmissionGates` decide whether a proposal is dropped, reinforces an active proposition or is stored, and `ConsolidationPass` folds a type's active propositions into one summary. Agents read it through `LongTermMemory`; adapters implement `PropositionRepository`, which deletes nothing.

Types in this package:

- [AdmissionGates](AdmissionGates.md)
- [AnswerProposer](AnswerProposer.md)
- [ConsolidationPass](ConsolidationPass.md)
- [KnowledgeType](KnowledgeType.md)
- [LongTermMemory](LongTermMemory.md)
- [LongTermReference](LongTermReference.md)
- [LongTermSettings](LongTermSettings.md)
- [Proposer](Proposer.md)
- [Proposition](Proposition.md)
- [PropositionQuery](PropositionQuery.md)
- [PropositionRepository](PropositionRepository.md)
- [PropositionStatus](PropositionStatus.md)
- [Questions](Questions.md)
- [SourceRef](SourceRef.md)

## Training

1. What is the package `com.davidparry.factory.domain.longterm` for?
2. Which types does it hold?

### Answers

1. Long-term memory: propositions that outlive a run, each scoped to a memory context, after DICE's propose, gate and persist pipeline.
2. `AdmissionGates`, `AnswerProposer`, `ConsolidationPass`, `KnowledgeType`, `LongTermMemory`, `LongTermReference`, `LongTermSettings`, `Proposer`, `Proposition`, `PropositionQuery`, `PropositionRepository`, `PropositionStatus`, `Questions`, `SourceRef`.
