# CosmosPropositionRepository

Package `com.davidparry.factory.adapter.azure`. Source: [backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosPropositionRepository.java](../../../../backends/factory-azure/src/main/java/com/davidparry/factory/adapter/azure/CosmosPropositionRepository.java).

## The type

Cosmos DB propositions, partitioned by context and keyed by an id from a patch increment on a counter document. An `active-` marker per subject is written in the same transactional batch as the proposition, so a context holds one active proposition per subject; the marker's id is a hash of the subject, which may be longer than an id allows or hold characters it may not. An update replaces the version it read, named by its ETag; one that raced another writer reads again, so the last of two concurrent updates wins. `findById` and `touchAccessed` find a proposition's context with a query across partitions. Only the context is narrowed in Cosmos DB; the rest of a query stays in `PropositionQuery.select`.

Public surface:

- `CosmosPropositionRepository(CosmosMemoryContainers containers)`
- `Proposition save(Proposition proposition)`
- `Optional<Proposition> findById(UUID id)`
- `List<Proposition> query(PropositionQuery query, Instant now)`
- `List<Proposition> findBySubject(ContextId context, String subject)`
- `void touchAccessed(Collection<UUID> ids, Instant now)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Azure Cosmos DB SDK.** CosmosClient, CosmosContainer, CosmosBatch, and CosmosPatchOperations in gateway mode. Writes that must land together, such as a board append or hide, a context addition or a proposition update, go as one transactional batch in one partition, and a replace names the ETag of the document it read, so Cosmos DB refuses it when another writer got there first. CosmosPropositionRepository uses `CosmosException` in this file.

## Training

1. What is `CosmosPropositionRepository` responsible for?
2. Which methods does `CosmosPropositionRepository` expose?
3. What does the test `aNewPropositionRefusedForAnyReasonButATakenSubjectFailsNamingTheContext` cover?

### Answers

1. Cosmos DB propositions, partitioned by context and keyed by an id from a patch increment on a counter document.
2. `save`, `findById`, `query`, `findBySubject`, `touchAccessed`.
3. `aNewPropositionRefusedForAnyReasonButATakenSubjectFailsNamingTheContext` in [backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosPropositionRepositoryTest.java](../../../../backends/factory-azure/src/test/java/com/davidparry/factory/adapter/azure/CosmosPropositionRepositoryTest.java) is the first test of `CosmosPropositionRepository`. It exercises the behavior named by that method: a new proposition refused for any reason but a taken subject fails naming the context. Other tests in that file: `anUpdateThatRacedAnotherWriterReadsAgainAndLands`, `anUpdateThatKeepsRacingGivesUpAfterTenAttempts`, `aReactivationWhoseReplaceRacedAnotherWriterReadsAgainAndClaimsItsSubject`, `aSubjectsMarkerIsNamedByTheHashOfTheSubject`, `anUpdateRefusedForAnyReasonButARaceFailsAtOnce`, `reactivatingAPropositionClaimsItsSubjectUnlessAnotherWriterClaimedItFirst`, `aSubjectThePropositionAlreadyHoldsNeedsNoNewClaim`, `anActivePropositionLeavingItsSubjectReleasesOnlyAClaimItHolds`, `touchingAPropositionRemovedMeanwhileIsNoFailureButAnyOtherFailureIs`. Tests in [backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosPropositionRepositoryIT.java](../../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosPropositionRepositoryIT.java): `aRefusedSecondActivePropositionKeepsItsSubjectOutOfTheError`, `aSubjectLongerThanAnIdStillHoldsOneActiveProposition`, `aPropositionOverADocumentsSizeIsRefusedWithoutItsText`, `aPropositionKeepsEveryNumberAndItsSources`, `aTouchOnAnIdNothingHoldsIsIgnored`, `propositionsWhoseDatabaseIsGoneFailNamingTheContextAndNotTheText`. [CosmosPropositionRepositoryIT](../../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosPropositionRepositoryIT.java) also runs the 11 tests of [PropositionRepositoryContract](../../contract/PropositionRepositoryContract.md).
