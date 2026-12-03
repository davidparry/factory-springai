# SchemaOutputCheck

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/SchemaOutputCheck.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/SchemaOutputCheck.java).

## The type

A rule's `when.output`: holds when the step's output, as JSON, matches the schema. An output that is not JSON never matches.

Public surface:

- `static SchemaOutputCheck of(JsonNode schema)`: The check for `schema`; refused when the schema does not compile or refers outside itself.
- `boolean matches(String output)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JSON Schema Validator.** networknt's validator for JSON Schema draft 2020-12. A step's human rules use it: an output rule's schema is matched against the step's result, and a person's answer is checked against its request's form. SchemaOutputCheck uses `Schema` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. `SchemaOutputCheck.of` uses `JsonNode`.

## Training

1. What is `SchemaOutputCheck` responsible for?
2. Which methods does `SchemaOutputCheck` expose?
3. What does the test `anOutputMatchesWhenItFitsTheSchema` cover?

### Answers

1. A rule's `when.output`: holds when the step's output, as JSON, matches the schema.
2. `of`, `matches`.
3. `anOutputMatchesWhenItFitsTheSchema` in [factory-core/src/test/java/com/davidparry/factory/adapter/human/SchemaOutputCheckTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/human/SchemaOutputCheckTest.java) is the first test of `SchemaOutputCheck`. It exercises the behavior named by that method: an output matches when it fits the schema. Other tests in that file: `aSchemaRefersOnlyInsideItself`, `problemsStopAtTwentyAndEscapeTheirPointers`, `aLinkTokenIsARandomVersionFourGuidAndOnlyItsHashIsKept`.
