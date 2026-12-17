# PropositionRepositoryContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/PropositionRepositoryContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/PropositionRepositoryContract.java).

## The type

What every `PropositionRepository` adapter must do: give each new proposition its own GUID and replace it when it is saved again, refuse an id it did not give, hold one active proposition per subject in a context, answer a query from its own context in the query's order, limit and text filter, record an access without revising, and keep the board entries a proposition was drawn from with their origin groups, its authority and when it held. A contested or revoked proposition sits beside the active one on its subject. Each backend's test extends this class and supplies an empty repository through `newRepository`.

Package-private and protected members:

- `protected ContextId BILLING = new ContextId("product:billing")`
- `protected ContextId SEARCH = new ContextId("product:search")`
- `protected Instant NOW = Instant.parse("2026-10-01T00:00:00Z")`
- `protected abstract PropositionRepository newRepository()`: A repository that holds no propositions.

Tests every implementation runs:

- `savingANewPropositionAssignsAnIdAndSavingItAgainReplacesIt`: Saving a new proposition assigns an id and saving it again replaces it.
- `anIdTheRepositoryDidNotAssignIsRefusedRatherThanStored`: An id the repository did not assign is refused rather than stored.
- `aQuerySeesOnlyItsOwnContext`: A query sees only its own context.
- `aQueryKeepsItsOrderLimitAndTextFilter`: A query keeps its order limit and text filter.
- `findBySubjectReturnsEveryStatusWithinTheContext`: Find by subject returns every status within the context.
- `aContextHoldsOneActivePropositionPerSubject`: A context holds one active proposition per subject.
- `touchingRecordsAccessWithoutRevisingTheContent`: Touching records access without revising the content.
- `touchingNothingTheRepositoryAssignedChangesNothing`: Touching nothing the repository assigned changes nothing.
- `aPropositionKeepsTheBoardEntriesItWasDrawnFrom`: A proposition keeps the board entries it was drawn from.
- `aPropositionKeepsItsAuthorityWhenItHeldAndTheOriginGroupOfEachSource`: A proposition keeps its authority when it held and the origin group of each source.
- `aContestedOrRevokedPropositionSitsBesideTheActiveOneAndAQueryLeavesItOut`: A contested or revoked proposition sits beside the active one and a query leaves it out.

Run by [InMemoryPropositionRepositoryTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryPropositionRepositoryTest.java) in `factory-test-contracts`, [DynamoPropositionRepositoryIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoPropositionRepositoryIT.java) in `backends/factory-aws`, [CosmosPropositionRepositoryIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosPropositionRepositoryIT.java) in `backends/factory-azure`, [JdbcPropositionRepositoryIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcPropositionRepositoryIT.java) in `backends/factory-jdbc`, [MongoPropositionRepositoryIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoPropositionRepositoryIT.java) in `backends/factory-mongodb`, [ObsidianPropositionRepositoryIT](../../../backends/factory-obsidian/src/integration/java/com/davidparry/factory/adapter/obsidian/ObsidianPropositionRepositoryIT.java) in `backends/factory-obsidian` and [RedisPropositionRepositoryIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisPropositionRepositoryIT.java) in `backends/factory-redis`.

The port it proves is [PropositionRepository](../domain/longterm/PropositionRepository.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. PropositionRepositoryContract uses `BeforeEach` in this file.

## Training

1. What is `PropositionRepositoryContract` responsible for?
2. Which tests does `PropositionRepositoryContract` run against each implementation?
3. Which test classes run `PropositionRepositoryContract`?

### Answers

1. What every `PropositionRepository` adapter must do: give each new proposition its own GUID and replace it when it is saved again, refuse an id it did not give, hold one active proposition per subject in a context, answer a query from its own context in the query's order, limit and text filter, record an access without revising, and keep the board entries a proposition was drawn from with their origin groups, its authority and when it held.
2. `savingANewPropositionAssignsAnIdAndSavingItAgainReplacesIt`, `anIdTheRepositoryDidNotAssignIsRefusedRatherThanStored`, `aQuerySeesOnlyItsOwnContext`, `aQueryKeepsItsOrderLimitAndTextFilter`, `findBySubjectReturnsEveryStatusWithinTheContext`, `aContextHoldsOneActivePropositionPerSubject`, `touchingRecordsAccessWithoutRevisingTheContent`, `touchingNothingTheRepositoryAssignedChangesNothing`, `aPropositionKeepsTheBoardEntriesItWasDrawnFrom`, `aPropositionKeepsItsAuthorityWhenItHeldAndTheOriginGroupOfEachSource`, `aContestedOrRevokedPropositionSitsBesideTheActiveOneAndAQueryLeavesItOut`.
3. [InMemoryPropositionRepositoryTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryPropositionRepositoryTest.java) in `factory-test-contracts`, [DynamoPropositionRepositoryIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoPropositionRepositoryIT.java) in `backends/factory-aws`, [CosmosPropositionRepositoryIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosPropositionRepositoryIT.java) in `backends/factory-azure`, [JdbcPropositionRepositoryIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcPropositionRepositoryIT.java) in `backends/factory-jdbc`, [MongoPropositionRepositoryIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoPropositionRepositoryIT.java) in `backends/factory-mongodb`, [ObsidianPropositionRepositoryIT](../../../backends/factory-obsidian/src/integration/java/com/davidparry/factory/adapter/obsidian/ObsidianPropositionRepositoryIT.java) in `backends/factory-obsidian` and [RedisPropositionRepositoryIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisPropositionRepositoryIT.java) in `backends/factory-redis`. Each extends it and supplies its own subject.
