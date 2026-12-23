# AnswerReader

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/AnswerReader.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/AnswerReader.java).

## The type

Reads a person's answer against the schema its request was opened with. A valid answer yields its outcome, its text fields as the note a rerun's agent sees, the answer itself with its keys sorted, and that form's SHA-256, which tells a repeated submission from a different one.

Public surface:

- `Read read(HumanRequest request, String body)`: `body`, read against `request`'s schema.

Nested interface `AnswerReader.Read`: What a submitted answer turned out to be.

Nested record `Read.Valid`:

- `Valid(String outcome, String note, String answer, String fingerprint)`

Nested record `Read.Invalid`:

- `Invalid(List<AnswerProblem> problems)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JSON Schema Validator.** networknt's validator for JSON Schema draft 2020-12. A reply is checked against the schema of its output record, and up to five of its errors are named before the reply is parsed. A pack's human rules use it too: an output rule's schema is matched against the step's result, and a person's answer is checked against its request's form. AnswerReader uses `Schema` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. AnswerReader uses `JacksonException` in this file.

## Training

1. What is `AnswerReader` responsible for?
2. Which methods does `AnswerReader` expose?
3. What does the test `theDefaultFormTakesAnOutcomeAndAnOptionalNote` cover?

### Answers

1. Reads a person's answer against the schema its request was opened with.
2. `read`.
3. `theDefaultFormTakesAnOutcomeAndAnOptionalNote` in [factory-core/src/test/java/com/davidparry/factory/adapter/human/AnswerReaderTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/human/AnswerReaderTest.java) is the first test of `AnswerReader`. It exercises the behavior named by that method: the default form takes an outcome and an optional note. Other tests in that file: `needsInfoNeedsANoteThatIsNotJustSpace`, `aRequirementBlockerNeedsReplacementCriteriaWhileADevelopmentFailureAcceptsAClarification`, `anAnswerOutsideTheFormIsInvalidWithPointersToTheFields`, `aPacksOwnFieldsAreCheckedAndTheirTextBecomesTheNote`, `anOutcomeRequiredForNothingIsRefusedAndAHintNeedNotNameAWidget`, `aBlankTextFieldIsLeftOutOfTheNote`, `theSameAnswerWithItsKeysInAnotherOrderHasTheSameFingerprint`, `theFormHidesTheOutcomeAndItsSubmitButton`, `aFieldThatIsNotTextIsRequiredWithoutALengthCheck`, `aFormIsRefusedWhenItsSchemaIsNotSound`.
