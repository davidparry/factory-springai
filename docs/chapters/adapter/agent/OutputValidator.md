# OutputValidator

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/OutputValidator.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/OutputValidator.java).

## The type

Checks the final reply against the output's JSON schema once schema repairs are over. Spring AI's validation advisor hands back the last invalid reply when its repairs run out, without saying so; this is how the agent finds out.

Package-private and protected members:

- `Optional<String> problems(String reply)`: Empty when the reply is valid.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JSON Schema Validator.** networknt's validator for JSON Schema draft 2020-12. A reply is checked against the schema of its output record, and up to five of its errors are named before the reply is parsed. A pack's human rules use it too: an output rule's schema is matched against the step's result, and a person's answer is checked against its request's form. OutputValidator uses `Error` in this file.
- **Spring AI response text cleaners.** CompositeResponseTextCleaner, MarkdownCodeBlockCleaner, ThinkingTagCleaner, WhitespaceCleaner, and ResponseTextCleaner strip markdown fences, thinking tags, and extra whitespace before JSON is parsed. OutputValidator uses `CompositeResponseTextCleaner` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. OutputValidator uses `JacksonException` in this file.

## Training

1. What is `OutputValidator` responsible for?
2. Which package-private or protected methods does `OutputValidator` declare?
3. What does the test `aValidReplyHasNoProblems` cover?

### Answers

1. Checks the final reply against the output's JSON schema once schema repairs are over.
2. `problems`.
3. `aValidReplyHasNoProblems` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/OutputValidatorTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/OutputValidatorTest.java) is the first test of `OutputValidator`. It exercises the behavior named by that method: a valid reply has no problems. Other tests in that file: `cleansTheReplyTheWayTheConverterDoesBeforeJudgingIt`, `namesWhatIsWrongWithoutQuotingTheReply`, `aMissingFieldIsNamedFromTheSchema`, `theUnitStepMayLeaveOutItsRunAndTheMethodsItAddsToTypesThatExist`, `theReviewMayLeaveOutWhetherItIsFinalAndAFindingItsHome`, `aReplyThatIsNotJsonIsReportedAsSuch`.
