# MongoPropositionRepository

Package `com.davidparry.factory.adapter.mongodb`. Source: [backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoPropositionRepository.java](../../../../backends/factory-mongodb/src/main/java/com/davidparry/factory/adapter/mongodb/MongoPropositionRepository.java).

## The type

MongoDB propositions, keyed by a GUID. A partial unique index on context and subject over ACTIVE propositions keeps a context to one active proposition per subject. Only the context is narrowed in MongoDB; the rest of a query stays in `PropositionQuery.select`.

Public surface:

- `MongoPropositionRepository(MongoMemoryCollections mongo)`
- `Proposition save(Proposition proposition)`
- `Optional<Proposition> findById(UUID id)`
- `List<Proposition> query(PropositionQuery query, Instant now)`
- `List<Proposition> findBySubject(ContextId context, String subject)`
- `void touchAccessed(Collection<UUID> ids, Instant now)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MongoDB Java driver.** MongoDatabase, MongoCollection, ClientSession, Filters, Updates, and Indexes. Board appends and hides and context saves, additions, reads and deletes run in transactions, which need a replica set; proposition and lease writes are single-document writes, and a partial unique index keeps one active proposition per subject. MongoPropositionRepository uses `Document` in this file.

## Training

1. What is `MongoPropositionRepository` responsible for?
2. Which methods does `MongoPropositionRepository` expose?
3. What does the test `aRefusedSecondActivePropositionKeepsItsSubjectOutOfTheError` cover?

### Answers

1. MongoDB propositions, keyed by a GUID.
2. `save`, `findById`, `query`, `findBySubject`, `touchAccessed`.
3. `aRefusedSecondActivePropositionKeepsItsSubjectOutOfTheError` in [backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoPropositionRepositoryIT.java](../../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoPropositionRepositoryIT.java) is the first test of `MongoPropositionRepository`. It exercises the behavior named by that method: a refused second active proposition keeps its subject out of the error. Other tests in that file: `noIdFindsNothing`. [MongoPropositionRepositoryIT](../../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoPropositionRepositoryIT.java) also runs the 11 tests of [PropositionRepositoryContract](../../contract/PropositionRepositoryContract.md).
