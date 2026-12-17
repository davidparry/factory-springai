# RedisDocuments

Package `com.davidparry.factory.adapter.redis`. Source: [backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisDocuments.java](../../../../backends/factory-redis/src/main/java/com/davidparry/factory/adapter/redis/RedisDocuments.java).

## The type

Memory documents as the JSON strings the scripts store, and the replies scripts hand back. The documents hold only strings, numbers, booleans and lists of maps, so a default mapper reads them exactly.

Package-private and protected members:

- `static String write(Map<String, Object> fields)`
- `static Map<String, Object> read(String json)`
- `static long number(List<?> reply, int index)`
- `static List<String> texts(Object reply)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. RedisDocuments uses `JsonMapper` in this file.

## Training

1. What is `RedisDocuments` responsible for?
2. Which package-private or protected methods does `RedisDocuments` declare?
3. Which project types use `RedisDocuments`?

### Answers

1. Memory documents as the JSON strings the scripts store, and the replies scripts hand back.
2. `write`, `read`, `number`, `texts`.
3. [RedisContextRepository](RedisContextRepository.md), [RedisEpisodeRepository](RedisEpisodeRepository.md), [RedisMemoryStore](RedisMemoryStore.md) and [RedisPropositionRepository](RedisPropositionRepository.md).
