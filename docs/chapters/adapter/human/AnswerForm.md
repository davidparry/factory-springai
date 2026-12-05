# AnswerForm

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/AnswerForm.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/AnswerForm.java).

## The type

The form a person answers a request with, as a JSON Schema and an RJSF uiSchema. The answer always carries an `outcome`, which the page's buttons set, and the fields a rule's `answer.properties` lists; with none listed it carries one comment, which a needs-info answer must fill. `required-for` names, for an outcome, the fields that answer must fill. No field outside the schema is accepted.

Public surface:

- `AnswerForm(String schema, String ui)`
- `String OUTCOME = "outcome"`
- `String COMMENT = "comment"`
- `static AnswerForm of(List<String> outcomes, JsonNode properties, Map<String, List<String>> requiredFor, Map<String, Hint> hints)`: The form for a rule that offers `outcomes`.

Nested record `AnswerForm.Hint`: How the page shows one field.

- `Hint(String widget, String placeholder, String help)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. `AnswerForm.of` uses `JsonNode`.

## Training

1. What is `AnswerForm` responsible for?
2. Which methods does `AnswerForm` expose?
3. Which project types use `AnswerForm`?

### Answers

1. The form a person answers a request with, as a JSON Schema and an RJSF uiSchema.
2. `of`.
3. [AnswerReader](AnswerReader.md) and [HumanBlock](../agent/HumanBlock.md).
