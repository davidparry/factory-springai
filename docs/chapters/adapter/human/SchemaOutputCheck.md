# SchemaOutputCheck

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/SchemaOutputCheck.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/SchemaOutputCheck.java).

## The type

A rule's `when.output`: holds when the step's output, as JSON, matches the schema. An output that is not JSON never matches.

Public surface:

- `static SchemaOutputCheck of(JsonNode schema)`: The check for `schema`; refused when the schema does not compile or refers outside itself.
- `boolean matches(String output)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JSON Schema Validator.** networknt's validator for JSON Schema draft 2020-12. A reply is checked against the schema of its output record, and up to five of its errors are named before the reply is parsed. A pack's human rules use it too: an output rule's schema is matched against the step's result, and a person's answer is checked against its request's form. SchemaOutputCheck uses `Schema` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. `SchemaOutputCheck.of` uses `JsonNode`.

## Training

1. What is `SchemaOutputCheck` responsible for?
2. Which methods does `SchemaOutputCheck` expose?
3. What does the test `anOutputMatchesWhenItFitsTheSchema` cover?

### Answers

1. A rule's `when.output`: holds when the step's output, as JSON, matches the schema.
2. `of`, `matches`.
3. `anOutputMatchesWhenItFitsTheSchema` in [factory-core/src/test/java/com/davidparry/factory/adapter/human/SchemaOutputCheckTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/human/SchemaOutputCheckTest.java) is the first test of `SchemaOutputCheck`. It exercises the behavior named by that method: an output matches when it fits the schema. Other tests in that file: `aSchemaRefersOnlyInsideItself`, `problemsStopAtTwentyAndEscapeTheirPointers`, `aLinkTokenIsARandomVersionFourGuidAndOnlyItsHashIsKept`.
