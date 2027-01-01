# ReadPriority

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/ReadPriority.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/ReadPriority.java).

## The type

How much a read matters when memory does not all fit the prompt. Required entries go in first and are never cut; if they cannot fit, the step fails instead. Preferred entries go in next, then optional ones.

Public surface:

- `REQUIRED`
- `PREFERRED`
- `OPTIONAL`

## Training

1. What is `ReadPriority` responsible for?
2. Which values does `ReadPriority` have?
3. Which project types use `ReadPriority`?

### Answers

1. How much a read matters when memory does not all fit the prompt.
2. `REQUIRED`, `PREFERRED`, `OPTIONAL`.
3. [ClasspathAgentPackLoader](../../adapter/agent/ClasspathAgentPackLoader.md), [ContextCandidate](../agent/ContextCandidate.md), [ContextPlanner](../agent/ContextPlanner.md), [EpisodeCandidates](../episodic/EpisodeCandidates.md), [FindingCandidates](../improvement/FindingCandidates.md), [LongTermCandidates](../agent/LongTermCandidates.md) and [MemoryRead](MemoryRead.md).
