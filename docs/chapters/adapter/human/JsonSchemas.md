# JsonSchemas

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/JsonSchemas.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/JsonSchemas.java).

## The type

Compiles the JSON Schemas a pack writes for a person's decision: draft 2020-12, with every `$ref` inside the schema itself, because a pack's schema never fetches from the network. A schema is checked against the draft's meta-schema, which ships in the validator, and its references are resolved when it compiles, so a mistake turns the pack away instead of a submit.

Package-private and protected members:

- `JsonMapper JSON = JsonMapper.builder().build()`
- `String DIALECT = "https://json-schema.org/draft/2020-12/schema"`
- `static Schema compile(JsonNode schema)`: `schema` compiled; refused when it is not an object, names another dialect, refers outside itself, breaks the meta-schema, or refers to a part of itself that is not there.
- `static List<AnswerProblem> problems(Schema schema, JsonNode instance)`: Where `instance` breaks `schema`, as JSON Pointer and a message; empty when it does not.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JSON Schema Validator.** networknt's validator for JSON Schema draft 2020-12. A reply is checked against the schema of its output record, and up to five of its errors are named before the reply is parsed. A pack's human rules use it too: an output rule's schema is matched against the step's result, and a person's answer is checked against its request's form. JsonSchemas uses `Error` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. JsonSchemas uses `JsonNode` in this file.

## Training

1. What is `JsonSchemas` responsible for?
2. Which package-private or protected methods does `JsonSchemas` declare?
3. Which project types use `JsonSchemas`?

### Answers

1. Compiles the JSON Schemas a pack writes for a person's decision: draft 2020-12, with every `$ref` inside the schema itself, because a pack's schema never fetches from the network.
2. `compile`, `problems`.
3. [AnswerForm](AnswerForm.md), [AnswerReader](AnswerReader.md), [EmailInbox](EmailInbox.md), [EntraTokens](EntraTokens.md), [MarkdownPage](MarkdownPage.md), [SchemaOutputCheck](SchemaOutputCheck.md), [SlackInbox](SlackInbox.md), [TeamsInbox](TeamsInbox.md) and 1 more.
