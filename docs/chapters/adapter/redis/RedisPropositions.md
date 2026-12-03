# RedisPropositions

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisPropositions.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisPropositions.java).

## The type

Redis propositions: a shared index maps each DICE proposition's id to its context, and each context keeps, under its hash tag, a hash of its propositions as JSON documents and a hash of their embeddings as Base64. A context's two hashes are written together by one script.

Public surface:

- `RedisPropositions(StringRedisTemplate redis, String keyPrefix, EmbeddingService embeddings)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Data Redis.** StringRedisTemplate, RedisScript, and RedisConnectionFactory on Lettuce, built by Boot from spring.data.redis.*. A snapshot save, a context save and a context's propositions each run as one Lua script, so the version check and the writes are one atomic step. The `RedisPropositions` constructor takes `StringRedisTemplate`.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. The `RedisPropositions` constructor takes `EmbeddingService`.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. RedisPropositions uses `Proposition` in this file.

## Training

1. What is `RedisPropositions` responsible for?
2. Which class does `RedisPropositions` extend?
3. What does the test `aPropositionItsContextNoLongerHoldsIsNotFound` cover?

### Answers

1. Redis propositions: a shared index maps each DICE proposition's id to its context, and each context keeps, under its hash tag, a hash of its propositions as JSON documents and a hash of their embeddings as Base64.
2. [StoredPropositionRepository](../longterm/StoredPropositionRepository.md), overriding `put`, `get`, `all`, `inContext`, `remove`, `size`.
3. `aPropositionItsContextNoLongerHoldsIsNotFound` in [backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisPropositionsTest.java](../../../../backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisPropositionsTest.java) is the first test of `RedisPropositions`. It exercises the behavior named by that method: a proposition its context no longer holds is not found. Other tests in that file: `aPropositionKeptWithoutAnEmbeddingIsFound`, `aContextIsWhateverDocumentsRedisRepliesFor`, `aPropositionRedisDoesNotSayItRemovedIsNotDeletedButLeavesTheIndex`.
