# DynamoPropositionRepository

Package `com.davidparry.factory.adapter.aws`. Source: [backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoPropositionRepository.java](../../../../backends/factory-aws/src/main/java/com/davidparry/factory/adapter/aws/DynamoPropositionRepository.java).

## The type

DynamoDB propositions, partitioned by context and keyed by an id from an atomic counter. An `ACTIVE#` marker per subject is written in the same transaction as the proposition, so a context holds one active proposition per subject; the marker's key is a hash of the subject, which may be longer than a sort key allows. A global secondary index from id to context serves `findById` and `touchAccessed`, and DynamoDB fills it moments after a save. Only the context is narrowed in DynamoDB; the rest of a query stays in `PropositionQuery.select`.

Public surface:

- `DynamoPropositionRepository(DynamoMemoryTables tables)`
- `Proposition save(Proposition proposition)`
- `Optional<Proposition> findById(UUID id)`
- `List<Proposition> query(PropositionQuery query, Instant now)`
- `List<Proposition> findBySubject(ContextId context, String subject)`
- `void touchAccessed(Collection<UUID> ids, Instant now)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **AWS SDK `SdkException`.** The SDK's own failure. The DynamoDB board, context and proposition stores catch it and rethrow it as an illegal state that says what could not be read or written, such as the work, the context or the proposition, and leaves the payload out. DynamoPropositionRepository uses `SdkException` in this file.
- **AWS SDK `DynamoDbClient`.** DynamoDB tables: factory-spend holds the shared token ledger, one item per recorded spend, when factory.spend.backend is dynamodb, and the memory tables hold the board, contexts, propositions and context leases when a memory part uses dynamodb. The board, context and proposition stores write each change as one TransactWriteItems call, so its checks and writes land together or not at all; a lease changes with one conditional write. DynamoPropositionRepository uses `AttributeValue` in this file.

## Training

1. What is `DynamoPropositionRepository` responsible for?
2. Which methods does `DynamoPropositionRepository` expose?
3. What does the test `aCancelledInsertIsNotWrittenUnlessItsSubjectWasTaken` cover?

### Answers

1. DynamoDB propositions, partitioned by context and keyed by an id from an atomic counter.
2. `save`, `findById`, `query`, `findBySubject`, `touchAccessed`.
3. `aCancelledInsertIsNotWrittenUnlessItsSubjectWasTaken` in [backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/DynamoPropositionRepositoryTest.java](../../../../backends/factory-aws/src/test/java/com/davidparry/factory/adapter/aws/DynamoPropositionRepositoryTest.java) is the first test of `DynamoPropositionRepository`. It exercises the behavior named by that method: a cancelled insert is not written unless its subject was taken. Other tests in that file: `anUpdateThatLostTheVersionItReadReadsAgainAndWrites`, `anUpdateThatKeepsLosingGivesUpAfterTenAttempts`, `aTouchOnAPropositionRemovedSinceTheIndexNamedItIsIgnored`. Tests in [backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoPropositionRepositoryIT.java](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoPropositionRepositoryIT.java): `aRefusedSecondActivePropositionKeepsItsSubjectOutOfTheError`, `aSubjectLongerThanASortKeyStillHoldsOneActiveProposition`, `anInactivePropositionHoldsNoSubjectUntilItIsMadeActiveWhileTheSubjectIsFree`, `aPropositionOverAnItemsSizeIsRefusedWithoutItsText`, `aPropositionKeepsEveryNumberAndItsSources`, `aTouchOnAnIdTheIndexNoLongerFindsIsIgnored`. [DynamoPropositionRepositoryIT](../../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoPropositionRepositoryIT.java) also runs the 11 tests of [PropositionRepositoryContract](../../contract/PropositionRepositoryContract.md).
