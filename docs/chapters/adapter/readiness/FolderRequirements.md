# FolderRequirements

Package `com.davidparry.factory.adapter.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/readiness/FolderRequirements.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/readiness/FolderRequirements.java).

## The type

Writes the accepted requirements into `requirements.json` under `factory.requirements.directory`, `target/requirements` by default, and into long-term memory. The file is the application's catalog: each acceptance adds its entries, and a later acceptance of the same id replaces that entry. The merged file is one pinned proposition on the application context. Each run context also keeps that work's own entries. `target/` is not tracked, so a run does not put the catalog in the working tree.

Public surface:

- `FolderRequirements(Path directory, String project, AdmissionGates gates, ContextLocks locks, Clock clock)`
- `void accepted(BoardView board, List<ContextId> contexts)`
- `RequirementsCatalog store(RequirementsCatalog incoming)`: Reads the file, merges `incoming`, and writes the catalog back.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. FolderRequirements uses `JsonNode` in this file.

## Training

1. What is `FolderRequirements` responsible for?
2. Which methods does `FolderRequirements` expose?
3. What does the test `twoAcceptancesAreOneFileAndOneApplicationMemory` cover?

### Answers

1. Writes the accepted requirements into `requirements.json` under `factory.requirements.directory`, `target/requirements` by default, and into long-term memory.
2. `accepted`, `store`.
3. `twoAcceptancesAreOneFileAndOneApplicationMemory` in [factory-core/src/test/java/com/davidparry/factory/adapter/readiness/FolderRequirementsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/readiness/FolderRequirementsTest.java) is the first test of `FolderRequirements`. It exercises the behavior named by that method: two acceptances are one file and one application memory. Other tests in that file: `aVerdictThatIsNotReadyWritesNothing`, `theApplicationContextIsNotAdmittedASecondTime`, `aFileThatCannotBeReadOrWrittenFails`, `aBlankProjectIsRefused`.
