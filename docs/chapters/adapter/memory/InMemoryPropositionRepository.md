# InMemoryPropositionRepository

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/InMemoryPropositionRepository.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/InMemoryPropositionRepository.java).

## The type

Propositions in this JVM's memory; they do not survive a restart. Each save assigns a new GUID.

Public surface:

- `Proposition save(Proposition proposition)`
- `Optional<Proposition> findById(UUID id)`
- `List<Proposition> query(PropositionQuery query, Instant now)`
- `List<Proposition> findBySubject(ContextId context, String subject)`
- `void touchAccessed(Collection<UUID> ids, Instant now)`

## Training

1. What is `InMemoryPropositionRepository` responsible for?
2. Which methods does `InMemoryPropositionRepository` expose?
3. Which suite tests `InMemoryPropositionRepository`?

### Answers

1. Propositions in this JVM's memory; they do not survive a restart.
2. `save`, `findById`, `query`, `findBySubject`, `touchAccessed`.
3. [factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryPropositionRepositoryTest.java](../../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryPropositionRepositoryTest.java) runs the 11 tests of [PropositionRepositoryContract](../../contract/PropositionRepositoryContract.md) against `InMemoryPropositionRepository`.
