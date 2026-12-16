# GoldenSet

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/GoldenSet.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/GoldenSet.java).

## The type

The saved readiness cases under `golden/readiness` on the classpath: what the golden tests judge, and what `ReadinessCanary` replays when it is on. A case names its status and the acceptance criteria a verdict must cite; an unknown status, or a case that cannot be read or parsed, fails the load. There are two cases, and they live in this repository beside the readiness prompt they judge.

Public surface:

- `List<String> READINESS`: The readiness cases, in the order they are replayed.
- `static List<GoldenCase> readiness(JsonMapper json)`
- `static GoldenCase load(JsonMapper json, String resource)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. `GoldenSet.readiness` uses `JsonMapper`.

## Training

1. What is `GoldenSet` responsible for?
2. Which methods does `GoldenSet` expose?
3. Which project types use `GoldenSet`?

### Answers

1. The saved readiness cases under `golden/readiness` on the classpath: what the golden tests judge, and what `ReadinessCanary` replays when it is on.
2. `readiness`, `load`.
3. [CanaryConfig](../../config/CanaryConfig.md).
