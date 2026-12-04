# RedisPropositions

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisPropositions.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisPropositions.java).

## The type

Redis propositions: a shared index maps each DICE proposition's id to its context, and each context keeps, under its hash tag, a hash of its propositions as JSON documents and a hash of their embeddings as Base64. A context's two hashes are written together by one script.

Public surface:

- `RedisPropositions(StringRedisTemplate redis, String keyPrefix, EmbeddingService embeddings)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Data Redis.** StringRedisTemplate, RedisScript, and RedisConnectionFactory on Lettuce, built by Boot from spring.data.redis.*. A snapshot save, a context save and a context's propositions each run as one Lua script, so the version check and the writes are one atomic step. The `RedisPropositions` constructor takes `StringRedisTemplate`.
- **Embabel embeddings.** The model long-term memory finds propositions by meaning with. LongTermEmbeddings takes the EmbeddingService Embabel's ModelProvider names as its default, all-MiniLM-L6-v2, which Embabel runs inside the JVM with ONNX, and each proposition store embeds a proposition's text with it; without one, memory is searched by its words. In `RedisPropositions`: `EmbeddingService` in the constructor.
- **DICE propositions.** One thing long-term memory holds: a statement with its context, confidence, decay, importance and status, and the entities it mentions. AnswerProposer and DecisionProposer make them from a completed run's answers and decisions, PropositionCodec writes them as JSON for the stores, and the admin API shows them. In `RedisPropositions`: `Proposition` in `put`.

## Training

1. What is `RedisPropositions` responsible for?
2. Which class does `RedisPropositions` extend?
3. What does the test `aPropositionItsContextNoLongerHoldsIsNotFound` cover?
4. Which Embabel pieces does `RedisPropositions` use, and where?

### Answers

1. Redis propositions: a shared index maps each DICE proposition's id to its context, and each context keeps, under its hash tag, a hash of its propositions as JSON documents and a hash of their embeddings as Base64.
2. [StoredPropositionRepository](../longterm/StoredPropositionRepository.md), overriding `put`, `get`, `all`, `inContext`, `remove`, `size`.
3. `aPropositionItsContextNoLongerHoldsIsNotFound` in [backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisPropositionsTest.java](../../../../backends/factory-redis/src/test/java/com/davidparry/factory/adapter/redis/RedisPropositionsTest.java) is the first test of `RedisPropositions`. It exercises the behavior named by that method: a proposition its context no longer holds is not found. Other tests in that file: `aPropositionKeptWithoutAnEmbeddingIsFound`, `aContextIsWhateverDocumentsRedisRepliesFor`, `aPropositionRedisDoesNotSayItRemovedIsNotDeletedButLeavesTheIndex`.
4. Embabel embeddings: `EmbeddingService` in the constructor. DICE propositions: `Proposition` in `put`.
