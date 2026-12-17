# OmissionReason

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/OmissionReason.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/OmissionReason.java).

## The type

Why a memory a source offered is not in the prompt.

Public surface:

- `OUT_OF_SCOPE`: It belongs to a context the work does not run in.
- `RETIRED`: It no longer holds: replaced, contradicted, contested, stale or withdrawn.
- `EFFECT_NOT_PERMITTED`: The agent may not use it for what it is, such as advice for an agent whose pack reads no episodes.
- `OTHER_CONTRACT`: It was written under another version of the agent's contract.
- `REPEATS_TASK`: It only repeats the task, such as the requirements a step was handed.
- `REPEATS_MEMORY`: It says what a memory already competing says.
- `SHADOW`: It comes from a staged pack block, and the agent is not yet one whose prompts hold staged memory.
- `CONTEXT_BUDGET`: It competed for room and was left out to fit the context window.
- `String code()`: The code a manifest's digest uses, such as `out-of-scope`.

## Training

1. What is `OmissionReason` responsible for?
2. Which methods does `OmissionReason` expose?
3. Which project types use `OmissionReason`?

### Answers

1. Why a memory a source offered is not in the prompt.
2. `code`.
3. [EligibilityPolicy](EligibilityPolicy.md), [MemoryComposer](MemoryComposer.md) and [MemoryPackManifest](MemoryPackManifest.md).
