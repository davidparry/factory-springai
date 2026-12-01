# PropositionRepository

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/PropositionRepository.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/PropositionRepository.java).

## The type

Keeps propositions, after DICE's `PropositionRepository`. Queries and subject lookups are scoped to one context, and a proposition keeps the board entries it was drawn from, in order; nothing is ever deleted, only moved out of `PropositionStatus.ACTIVE`.

Public surface:

- `Proposition save(Proposition proposition)`: Stores a new proposition, one whose id is null, under a fresh GUID, or replaces the stored one with the same id.
- `Optional<Proposition> findById(UUID id)`: The proposition with this id, whatever its context, or empty when there is none.
- `List<Proposition> query(PropositionQuery query, Instant now)`: Matching propositions in the query's order, at most its limit.
- `List<Proposition> findBySubject(ContextId context, String subject)`: Propositions in the context about the subject, whatever their status, oldest first.
- `void touchAccessed(Collection<UUID> ids, Instant now)`: Records that these propositions were just put in front of a model: their last access becomes `now`, and their content and revision time stay as they are.

Implemented by [CosmosPropositionRepository](../../adapter/azure/CosmosPropositionRepository.md), [DynamoPropositionRepository](../../adapter/aws/DynamoPropositionRepository.md), [InMemoryPropositionRepository](../../adapter/memory/InMemoryPropositionRepository.md), [JdbcPropositionRepository](../../adapter/jdbc/JdbcPropositionRepository.md), [MongoPropositionRepository](../../adapter/mongodb/MongoPropositionRepository.md), [ObsidianPropositionRepository](../../adapter/obsidian/ObsidianPropositionRepository.md) and [RedisPropositionRepository](../../adapter/redis/RedisPropositionRepository.md).

The shared test suite for implementations is [PropositionRepositoryContract](../../contract/PropositionRepositoryContract.md).

## Training

1. What is `PropositionRepository` responsible for?
2. Which methods does `PropositionRepository` expose?
3. Which classes implement `PropositionRepository`?

### Answers

1. Keeps propositions, after DICE's `PropositionRepository`.
2. `save`, `findById`, `query`, `findBySubject`, `touchAccessed`.
3. `CosmosPropositionRepository`, `DynamoPropositionRepository`, `InMemoryPropositionRepository`, `JdbcPropositionRepository`, `MongoPropositionRepository`, `ObsidianPropositionRepository`, `RedisPropositionRepository`.
