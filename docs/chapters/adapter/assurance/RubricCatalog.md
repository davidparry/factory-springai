# RubricCatalog

Package `com.davidparry.factory.adapter.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/assurance/RubricCatalog.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/assurance/RubricCatalog.java).

## The type

The rubrics the packs declare, one `rubric.json` beside an agent's `agent.md`.

Public surface:

- `RubricCatalog(ResourcePatternResolver resolver, JsonMapper json)`
- `Map<AgentId, Rubric> load()`: Every declared rubric, keyed by the agent whose directory holds it.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. The `RubricCatalog` constructor takes `ResourcePatternResolver`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. The `RubricCatalog` constructor takes `JsonMapper`.

## Training

1. What is `RubricCatalog` responsible for?
2. Which methods does `RubricCatalog` expose?
3. What does the test `aRubricIsKeyedByTheDirectoryThatHoldsIt` cover?

### Answers

1. The rubrics the packs declare, one `rubric.json` beside an agent's `agent.md`.
2. `load`.
3. `aRubricIsKeyedByTheDirectoryThatHoldsIt` in [factory-core/src/test/java/com/davidparry/factory/adapter/assurance/RubricCatalogTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/assurance/RubricCatalogTest.java) is the first test of `RubricCatalog`. It exercises the behavior named by that method: a rubric is keyed by the directory that holds it. Other tests in that file: `aRubricWithNoCriteriaFailsToLoad`, `aRubricThatCannotBeReadFailsToLoad`, `aRubricWithNoFileNameOrDirectoryFailsToLoad`.
