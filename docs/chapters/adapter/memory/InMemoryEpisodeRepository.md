# InMemoryEpisodeRepository

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/InMemoryEpisodeRepository.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/InMemoryEpisodeRepository.java).

## The type

Episodes in this JVM's memory, by id; they do not survive a restart.

Public surface:

- `boolean record(Episode episode)`
- `List<Episode> query(EpisodeQuery query)`

## Training

1. What is `InMemoryEpisodeRepository` responsible for?
2. Which methods does `InMemoryEpisodeRepository` expose?
3. Which suite tests `InMemoryEpisodeRepository`?

### Answers

1. Episodes in this JVM's memory, by id; they do not survive a restart.
2. `record`, `query`.
3. [factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryEpisodeRepositoryTest.java](../../../../factory-test-contracts/src/test/java/com/davidparry/factory/contract/InMemoryEpisodeRepositoryTest.java) runs the 4 tests of [EpisodeRepositoryContract](../../contract/EpisodeRepositoryContract.md) against `InMemoryEpisodeRepository`.
