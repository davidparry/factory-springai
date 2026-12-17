# AdmissionPolicy

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/AdmissionPolicy.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/AdmissionPolicy.java).

## The type

Decides what becomes of a proposal from what its context already holds, without writing anything: the `Decision` lists the propositions to save, in the order they must be saved, and `MemoryAdmissionService` saves them while the context is locked.

Public surface:

- `Decision decide(Proposition proposal, Holdings holdings, Instant now)`

Nested interface `AdmissionPolicy.Holdings`: What the proposal's context holds, read when a policy first asks for it.

- `List<Proposition> onSubject(String subject)`: Every proposition under `subject`, whatever its status, oldest first.
- `List<Proposition> active(KnowledgeType type)`: The active propositions of `type`.

Nested record `AdmissionPolicy.Decision`: What became of a proposal, and what to save for it: a proposition leaving `PropositionStatus.ACTIVE` comes before the one that takes its subject.

- `Decision(Admission admission, List<Proposition> writes)`

Implemented by [FactAdmissionPolicy](FactAdmissionPolicy.md) and [GateAdmissionPolicy](GateAdmissionPolicy.md).

## Training

1. What is `AdmissionPolicy` responsible for?
2. Which methods does `AdmissionPolicy` expose?
3. Which classes implement `AdmissionPolicy`?

### Answers

1. Decides what becomes of a proposal from what its context already holds, without writing anything: the `Decision` lists the propositions to save, in the order they must be saved, and `MemoryAdmissionService` saves them while the context is locked.
2. `decide`.
3. `FactAdmissionPolicy`, `GateAdmissionPolicy`.
