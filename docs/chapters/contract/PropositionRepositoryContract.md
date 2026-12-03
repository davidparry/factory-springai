# PropositionRepositoryContract

Package `com.davidparry.factory.contract`. Source: [factory-test-contracts/src/main/java/com/davidparry/factory/contract/PropositionRepositoryContract.java](../../../factory-test-contracts/src/main/java/com/davidparry/factory/contract/PropositionRepositoryContract.java).

## The type

What every store of DICE propositions must do: keep a proposition whole under its id, file it under its context, find it by what it mentions, its status, its grounding and its level, answer DICE's queries over a context, and delete it; with an embedding model, find propositions by meaning, and without one, by words. Each backend's test extends this class and supplies a repository on a reachable backend through `newPropositions(EmbeddingService)`.

Package-private and protected members:

- `protected abstract PropositionRepository newPropositions(EmbeddingService embeddings)`: A repository on a reachable backend, embedding with `embeddings`, or by words only when it is `null`.

Tests every implementation runs:

- `keepsAPropositionWholeUnderItsId`: Keeps a proposition whole under its id.
- `replacesWhatItsIdHeld`: Replaces what its id held.
- `filesEachPropositionUnderItsContext`: Files each proposition under its context.
- `findsPropositionsByMentionStatusGroundingAndLevel`: Finds propositions by mention status grounding and level.
- `answersDiceQueriesOverAContext`: Answers dice queries over a context.
- `deletesOneProposition`: Deletes one proposition.
- `findsPropositionsByMeaningWithAnEmbeddingModel`: Finds propositions by meaning with an embedding model.
- `searchesByWordsWithoutAnEmbeddingModel`: Searches by words without an embedding model.

Run by [InMemoryPropositionRepositoryTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryPropositionRepositoryTest.java) in `factory-test-contracts`, [MapPropositionRepositoryTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/MapPropositionRepositoryTest.java) in `factory-test-contracts`, [DynamoPropositionRepositoryIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoPropositionRepositoryIT.java) in `backends/factory-aws`, [CosmosPropositionRepositoryIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosPropositionRepositoryIT.java) in `backends/factory-azure`, [JdbcPropositionRepositoryIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcPropositionRepositoryIT.java) in `backends/factory-jdbc`, [MongoPropositionRepositoryIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoPropositionRepositoryIT.java) in `backends/factory-mongodb`, [ObsidianPropositionRepositoryIT](../../../backends/factory-obsidian/src/integration/java/com/davidparry/factory/adapter/obsidian/ObsidianPropositionRepositoryIT.java) in `backends/factory-obsidian` and [RedisPropositionRepositoryIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisPropositionRepositoryIT.java) in `backends/factory-redis`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JUnit Jupiter.** JUnit's test engine for the JUnit Platform. A contract suite is an abstract class of @Test methods with a @BeforeEach that builds a fresh subject. JUnit runs every inherited test once in each subclass, so each implementation's test class proves the same behavior on its own adapter. PropositionRepositoryContract uses `Test` in this file.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. PropositionRepositoryContract uses `RetrievableIdentifier` in this file.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. PropositionRepositoryContract uses `EmbeddingService` in this file.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. PropositionRepositoryContract uses `EntityMention` in this file.

## Training

1. What is `PropositionRepositoryContract` responsible for?
2. Which tests does `PropositionRepositoryContract` run against each implementation?
3. Which test classes run `PropositionRepositoryContract`?

### Answers

1. What every store of DICE propositions must do: keep a proposition whole under its id, file it under its context, find it by what it mentions, its status, its grounding and its level, answer DICE's queries over a context, and delete it; with an embedding model, find propositions by meaning, and without one, by words.
2. `keepsAPropositionWholeUnderItsId`, `replacesWhatItsIdHeld`, `filesEachPropositionUnderItsContext`, `findsPropositionsByMentionStatusGroundingAndLevel`, `answersDiceQueriesOverAContext`, `deletesOneProposition`, `findsPropositionsByMeaningWithAnEmbeddingModel`, `searchesByWordsWithoutAnEmbeddingModel`.
3. [InMemoryPropositionRepositoryTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryPropositionRepositoryTest.java) in `factory-test-contracts`, [MapPropositionRepositoryTest](../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/MapPropositionRepositoryTest.java) in `factory-test-contracts`, [DynamoPropositionRepositoryIT](../../../backends/factory-aws/src/integration/java/com/davidparry/factory/adapter/aws/DynamoPropositionRepositoryIT.java) in `backends/factory-aws`, [CosmosPropositionRepositoryIT](../../../backends/factory-azure/src/integration/java/com/davidparry/factory/adapter/azure/CosmosPropositionRepositoryIT.java) in `backends/factory-azure`, [JdbcPropositionRepositoryIT](../../../backends/factory-jdbc/src/integration/java/com/davidparry/factory/adapter/jdbc/JdbcPropositionRepositoryIT.java) in `backends/factory-jdbc`, [MongoPropositionRepositoryIT](../../../backends/factory-mongodb/src/integration/java/com/davidparry/factory/adapter/mongodb/MongoPropositionRepositoryIT.java) in `backends/factory-mongodb`, [ObsidianPropositionRepositoryIT](../../../backends/factory-obsidian/src/integration/java/com/davidparry/factory/adapter/obsidian/ObsidianPropositionRepositoryIT.java) in `backends/factory-obsidian` and [RedisPropositionRepositoryIT](../../../backends/factory-redis/src/integration/java/com/davidparry/factory/adapter/redis/RedisPropositionRepositoryIT.java) in `backends/factory-redis`. Each extends it and supplies its own subject.
