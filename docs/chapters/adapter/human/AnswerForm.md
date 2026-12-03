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

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. `AnswerForm.of` uses `JsonNode`.

## Training

1. What is `AnswerForm` responsible for?
2. Which methods does `AnswerForm` expose?
3. Which project types use `AnswerForm`?

### Answers

1. The form a person answers a request with, as a JSON Schema and an RJSF uiSchema.
2. `of`.
3. [AnswerReader](AnswerReader.md) and [HumanBlock](../pass/HumanBlock.md).
