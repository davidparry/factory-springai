# package-info

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/package-info.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/package-info.java).

## The type

Long-term memory: propositions that outlive a run, each scoped to a memory context, after DICE's propose, gate and persist pipeline. A `Proposer` reads a completed run's board, and `MemoryAdmissionService` is the one way a proposal is written: under the context's lock, an `AdmissionPolicy` decides whether it is dropped, reinforces what is held, or is stored. A `Consolidator` then builds the level-1 propositions. Off by default, `factory.memory.v2.knowledge.enabled` swaps `GateAdmissionPolicy` and `ConsolidationPass` for `FactAdmissionPolicy`, which judges by `FactKey` and `Authority`, and `TopicViewBuilder`. Agents read it through `LongTermMemory`; adapters implement `PropositionRepository`, which deletes nothing.

Types in this package:

- [Admission](Admission.md)
- [AdmissionPolicy](AdmissionPolicy.md)
- [AnswerProposer](AnswerProposer.md)
- [Authority](Authority.md)
- [ConsolidationPass](ConsolidationPass.md)
- [Consolidator](Consolidator.md)
- [FactAdmissionPolicy](FactAdmissionPolicy.md)
- [FactKey](FactKey.md)
- [GateAdmissionPolicy](GateAdmissionPolicy.md)
- [KnowledgeType](KnowledgeType.md)
- [LongTermMemory](LongTermMemory.md)
- [LongTermReference](LongTermReference.md)
- [LongTermSettings](LongTermSettings.md)
- [MemoryAdmissionService](MemoryAdmissionService.md)
- [Proposer](Proposer.md)
- [Proposition](Proposition.md)
- [PropositionQuery](PropositionQuery.md)
- [PropositionRepository](PropositionRepository.md)
- [PropositionStatus](PropositionStatus.md)
- [SourceRef](SourceRef.md)
- [TopicViewBuilder](TopicViewBuilder.md)
- [Validity](Validity.md)

## Training

1. What is the package `com.davidparry.factory.domain.longterm` for?
2. Which types does it hold?

### Answers

1. Long-term memory: propositions that outlive a run, each scoped to a memory context, after DICE's propose, gate and persist pipeline.
2. `Admission`, `AdmissionPolicy`, `AnswerProposer`, `Authority`, `ConsolidationPass`, `Consolidator`, `FactAdmissionPolicy`, `FactKey`, `GateAdmissionPolicy`, `KnowledgeType`, `LongTermMemory`, `LongTermReference`, `LongTermSettings`, `MemoryAdmissionService`, `Proposer`, `Proposition`, `PropositionQuery`, `PropositionRepository`, `PropositionStatus`, `SourceRef`, `TopicViewBuilder`, `Validity`.
