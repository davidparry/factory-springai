# KnowledgeType

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/KnowledgeType.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/KnowledgeType.java).

## The type

What kind of knowledge a proposition holds, after DICE's `KnowledgeType`.

Public surface:

- `SEMANTIC`: A fact about the domain, true until revised.
- `EPISODIC`: Something that happened, such as a verdict; it matters less as it ages.
- `PROCEDURAL`: How things are done here, such as an answer a person gave.
- `WORKING`: Scratch knowledge for the work in hand.

## Training

1. What is `KnowledgeType` responsible for?
2. Which values does `KnowledgeType` have?
3. Which project types use `KnowledgeType`?

### Answers

1. What kind of knowledge a proposition holds, after DICE's `KnowledgeType`.
2. `SEMANTIC`, `EPISODIC`, `PROCEDURAL`, `WORKING`.
3. [AnswerProposer](AnswerProposer.md), [ArchitectureMemory](../../adapter/readiness/ArchitectureMemory.md), [ClasspathAgentPackLoader](../../adapter/agent/ClasspathAgentPackLoader.md), [ConsolidationPass](ConsolidationPass.md), [DecisionProposer](../readiness/DecisionProposer.md), [JdbcPropositionRepository](../../adapter/jdbc/JdbcPropositionRepository.md), [LongTermReference](LongTermReference.md), [MemoryDocuments](../../adapter/memory/MemoryDocuments.md) and 7 more.
