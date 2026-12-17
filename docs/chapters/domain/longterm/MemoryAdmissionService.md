# MemoryAdmissionService

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/MemoryAdmissionService.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/MemoryAdmissionService.java).

## The type

The one way knowledge is written to long-term memory: each proposal is judged by the `AdmissionPolicy`, and what it decides is saved, while the proposal's context is locked, so no two writers judge a context from the same reading. `holding` keeps the lock across many admissions and whatever must see all of them, such as consolidation. The locks are not reentrant: work done while holding a context does not call this service for it again.

Public surface:

- `MemoryAdmissionService(PropositionRepository repository, AdmissionPolicy policy, ContextLocks locks)`
- `Admission admit(Proposition proposal, Instant now)`: Admits one proposal under its context's lock.
- `void holding(ContextId context, Consumer<Admitter> work)`: Runs `work` while `context` is locked.
- `Optional<Proposition> revoke(UUID id, Instant now)`: Withdraws a proposition: from `now` it is REVOKED and no longer holds.

Nested interface `MemoryAdmissionService.Admitter`: Admits proposals for the context whose lock is held.

- `Admission admit(Proposition proposal, Instant now)`

## Training

1. What is `MemoryAdmissionService` responsible for?
2. Which methods does `MemoryAdmissionService` expose?
3. What does the test `eachAdmissionDecidesAndWritesWhileItsContextIsLocked` cover?

### Answers

1. The one way knowledge is written to long-term memory: each proposal is judged by the `AdmissionPolicy`, and what it decides is saved, while the proposal's context is locked, so no two writers judge a context from the same reading.
2. `admit`, `holding`, `revoke`.
3. `eachAdmissionDecidesAndWritesWhileItsContextIsLocked` in [factory-core/src/test/java/com/davidparry/factory/domain/longterm/MemoryAdmissionServiceTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/longterm/MemoryAdmissionServiceTest.java) is the first test of `MemoryAdmissionService`. It exercises the behavior named by that method: each admission decides and writes while its context is locked. Other tests in that file: `holdingAContextAdmitsManyProposalsUnderOneLockAndRefusesAnotherContextsProposal`, `aPolicyReadsEachSubjectAndTypeOnceAndItsWritesAreSavedInOrder`, `revokingWithdrawsAPropositionUnderItsContextsLock`.
