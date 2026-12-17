# Admission

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/Admission.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/Admission.java).

## The type

What `MemoryAdmissionService.admit` did with a proposal.

Public surface:

- `REJECTED`: Less confident than the admission floor, or about no entity; nothing was stored.
- `UNCHANGED`: It came from entries that are already the evidence of what is held.
- `REINFORCED`: A held proposition that says the same absorbed it as evidence.
- `SUPERSEDED`: It replaced the active statement on its subject.
- `CONTRADICTED`: It replaced an active answer to a similar question.
- `CONTESTED`: It disagrees with an active statement of more authority, and was kept beside it.
- `ADDED`: It was stored as new knowledge.

## Training

1. What is `Admission` responsible for?
2. Which values does `Admission` have?
3. Which project types use `Admission`?

### Answers

1. What `MemoryAdmissionService.admit` did with a proposal.
2. `REJECTED`, `UNCHANGED`, `REINFORCED`, `SUPERSEDED`, `CONTRADICTED`, `CONTESTED`, `ADDED`.
3. [AdmissionPolicy](AdmissionPolicy.md), [FactAdmissionPolicy](FactAdmissionPolicy.md), [GateAdmissionPolicy](GateAdmissionPolicy.md) and [MemoryAdmissionService](MemoryAdmissionService.md).
