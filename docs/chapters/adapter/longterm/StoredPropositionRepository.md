# StoredPropositionRepository

Package `com.davidparry.factory.adapter.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/longterm/StoredPropositionRepository.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/longterm/StoredPropositionRepository.java).

## The type

A DICE proposition repository over a backend that keeps each proposition by its id, filed under its context, with the embedding of its text when there is an embedding model. Queries are DICE's own, run in this process over what the backend returns for the context asked about; vector search compares each candidate's stored embedding with the query's, and embeds a candidate stored without one.

Public surface:

- `PropositionStoreType getStoreType()`
- `boolean getSupportsVector()`
- `String getLuceneSyntaxNotes()`
- `Proposition save(Proposition proposition)`
- `Proposition findById(String id)`
- `List<Proposition> findAll()`
- `List<Proposition> findByContextIdValue(String contextIdValue)`
- `List<Proposition> findByEntity(RetrievableIdentifier entityIdentifier)`
- `List<Proposition> findByStatus(PropositionStatus status)`
- `List<Proposition> findByGrounding(String chunkId)`
- `List<Proposition> findByMinLevel(int minLevel)`
- `boolean delete(String id)`
- `int count()`
- `List<Proposition> query(PropositionQuery query)`: DICE's query, over the propositions of the context it names, or over all when it names none.
- `List<SimilarityResult<Proposition>> findSimilarWithScores(TextSimilaritySearchRequest request)`
- `List<SimilarityResult<Proposition>> findSimilarWithScores(TextSimilaritySearchRequest request, PropositionQuery query)`

Extended by [CosmosPropositions](../azure/CosmosPropositions.md), [DynamoPropositions](../aws/DynamoPropositions.md), [JdbcPropositions](../jdbc/JdbcPropositions.md), [MongoPropositions](../mongodb/MongoPropositions.md), [ObsidianPropositions](../obsidian/ObsidianPropositions.md) and [RedisPropositions](../redis/RedisPropositions.md).

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel similarity search.** The request and the scored results of a search by meaning, and the identifier Embabel's RAG module gives what it finds. StoredPropositionRepository answers DICE's similarity searches with them over each backend's propositions, comparing their stored embeddings with the query's. In `StoredPropositionRepository`: `RetrievableIdentifier` in `findByEntity`; `SimilarityResult` and `TextSimilaritySearchRequest` in `findSimilarWithScores` and `similar`.
- **Embabel embeddings.** The model long-term memory finds propositions by meaning with. LongTermEmbeddings takes the EmbeddingService Embabel's ModelProvider names as its default, all-MiniLM-L6-v2, which Embabel runs inside the JVM with ONNX, and each proposition store embeds a proposition's text with it; without one, memory is searched by its words. In `StoredPropositionRepository`: `EmbeddingService` in `embeddings` and the constructor.
- **DICE propositions.** One thing long-term memory holds: a statement with its context, confidence, decay, importance and status, and the entities it mentions. AnswerProposer and DecisionProposer make them from a completed run's answers and decisions, PropositionCodec writes them as JSON for the stores, and the admin API shows them. In `StoredPropositionRepository`: `Proposition` in `Stored.proposition`, the `Stored` constructor, `put`, `save` and 11 more; `PropositionStatus` in `findByStatus`.
- **DICE proposition repository.** The SPI long-term memory is kept behind, read with a PropositionQuery by context, confidence, importance and order, and searched by meaning or by words. StoredPropositionRepository implements it once over each backend's proposition store, the memory backend uses DICE's InMemoryPropositionRepository, and PropositionRepositoryContract holds them all to the same behaviour. In `StoredPropositionRepository`: `PropositionQuery` in `query`, `findSimilarWithScores` and `candidates`; `PropositionRepository`, which `StoredPropositionRepository` implements, and in `view`; `PropositionStoreType` in `getStoreType`; `InMemoryPropositionRepository` in `view`.

## Training

1. What is `StoredPropositionRepository` responsible for?
2. Which methods does `StoredPropositionRepository` expose?
3. What does the test `keepsPropositionsByIdAndContextAndFindsThemByWhatTheyHold` cover?
4. Which Embabel pieces does `StoredPropositionRepository` use, and where?

### Answers

1. A DICE proposition repository over a backend that keeps each proposition by its id, filed under its context, with the embedding of its text when there is an embedding model.
2. `getStoreType`, `getSupportsVector`, `getLuceneSyntaxNotes`, `save`, `findById`, `findAll`, `findByContextIdValue`, `findByEntity`, `findByStatus`, `findByGrounding`, `findByMinLevel`, `delete`, `count`, `query`, `findSimilarWithScores`.
3. `keepsPropositionsByIdAndContextAndFindsThemByWhatTheyHold` in [factory-core/src/test/java/com/davidparry/factory/adapter/longterm/StoredPropositionRepositoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/longterm/StoredPropositionRepositoryTest.java) is the first test of `StoredPropositionRepository`. It exercises the behavior named by that method: keeps propositions by id and context and finds them by what they hold. Other tests in that file: `searchesByMeaningOverAContextAndEmbedsEachTextOnce`, `embedsACandidateStoredWithoutAVectorOrWithOneOfAnotherSize`, `searchesNothingByMeaningWithoutAnEmbeddingModel`, `aBackendFailureNamesWhatWasReadOrWrittenButNotItsText`, `aZeroVectorIsSimilarToNothing`, `theCodecReadsBackWhatItWrote`.
4. Embabel similarity search: `RetrievableIdentifier` in `findByEntity`; `SimilarityResult` and `TextSimilaritySearchRequest` in `findSimilarWithScores` and `similar`. Embabel embeddings: `EmbeddingService` in `embeddings` and the constructor. DICE propositions: `Proposition` in `Stored.proposition`, the `Stored` constructor, `put`, `save` and 11 more; `PropositionStatus` in `findByStatus`. DICE proposition repository: `PropositionQuery` in `query`, `findSimilarWithScores` and `candidates`; `PropositionRepository`, which `StoredPropositionRepository` implements, and in `view`; `PropositionStoreType` in `getStoreType`; `InMemoryPropositionRepository` in `view`.
