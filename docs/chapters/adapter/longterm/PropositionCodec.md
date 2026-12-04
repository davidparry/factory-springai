# PropositionCodec

Package `com.davidparry.factory.adapter.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/longterm/PropositionCodec.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/longterm/PropositionCodec.java).

## The type

A DICE proposition as the JSON document a backend stores, and an embedding as the Base64 of its floats, little-endian; both read back as they were written.

Public surface:

- `static String write(Proposition proposition)`
- `static Proposition read(String document)`
- `static String vector(float[] embedding)`: `embedding` as text, or `null` when there is none.
- `static float[] vector(String encoded)`: The embedding `vector(float[])` wrote, or `null` when it wrote none.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. PropositionCodec uses `JsonMapper` in this file.
- **DICE propositions.** One thing long-term memory holds: a statement with its context, confidence, decay, importance and status, and the entities it mentions. AnswerProposer and DecisionProposer make them from a completed run's answers and decisions, PropositionCodec writes them as JSON for the stores, and the admin API shows them. In `PropositionCodec`: `Proposition` in `write` and `read`.

## Training

1. What is `PropositionCodec` responsible for?
2. Which methods does `PropositionCodec` expose?
3. Which project types use `PropositionCodec`?
4. Which Embabel pieces does `PropositionCodec` use, and where?

### Answers

1. A DICE proposition as the JSON document a backend stores, and an embedding as the Base64 of its floats, little-endian; both read back as they were written.
2. `write`, `read`, `vector`.
3. [CosmosPropositions](../azure/CosmosPropositions.md), [DynamoPropositions](../aws/DynamoPropositions.md), [JdbcPropositions](../jdbc/JdbcPropositions.md), [MongoPropositions](../mongodb/MongoPropositions.md), [ObsidianNotes](../obsidian/ObsidianNotes.md), [ObsidianPropositions](../obsidian/ObsidianPropositions.md) and [RedisPropositions](../redis/RedisPropositions.md).
4. DICE propositions: `Proposition` in `write` and `read`.
