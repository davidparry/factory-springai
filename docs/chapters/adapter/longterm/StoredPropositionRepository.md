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

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. `StoredPropositionRepository.findByEntity` uses `RetrievableIdentifier`.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. `StoredPropositionRepository.findSimilarWithScores` uses `SimilarityResult`.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. StoredPropositionRepository implements `PropositionRepository`.

## Training

1. What is `StoredPropositionRepository` responsible for?
2. Which methods does `StoredPropositionRepository` expose?
3. What does the test `keepsPropositionsByIdAndContextAndFindsThemByWhatTheyHold` cover?

### Answers

1. A DICE proposition repository over a backend that keeps each proposition by its id, filed under its context, with the embedding of its text when there is an embedding model.
2. `getStoreType`, `getSupportsVector`, `getLuceneSyntaxNotes`, `save`, `findById`, `findAll`, `findByContextIdValue`, `findByEntity`, `findByStatus`, `findByGrounding`, `findByMinLevel`, `delete`, `count`, `query`, `findSimilarWithScores`.
3. `keepsPropositionsByIdAndContextAndFindsThemByWhatTheyHold` in [factory-core/src/test/java/com/davidparry/factory/adapter/longterm/StoredPropositionRepositoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/longterm/StoredPropositionRepositoryTest.java) is the first test of `StoredPropositionRepository`. It exercises the behavior named by that method: keeps propositions by id and context and finds them by what they hold. Other tests in that file: `searchesByMeaningOverAContextAndEmbedsEachTextOnce`, `embedsACandidateStoredWithoutAVectorOrWithOneOfAnotherSize`, `searchesNothingByMeaningWithoutAnEmbeddingModel`, `aBackendFailureNamesWhatWasReadOrWrittenButNotItsText`, `aZeroVectorIsSimilarToNothing`, `theCodecReadsBackWhatItWrote`.
