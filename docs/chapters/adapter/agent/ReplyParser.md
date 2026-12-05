# ReplyParser

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/ReplyParser.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/ReplyParser.java).

## The type

Reads a reply as the agent's output type. A typed reply that still fails its JSON schema after the model's repairs becomes a `StepFailureException` whose message names the problem but never quotes the reply.

Package-private and protected members:

- `StructuredOutputConverter<O> converter()`: What Spring AI converts the final reply with, `null` for an agent that answers in text.
- `O parse(ResponseEntity<ChatResponse, O> answer, CallTrace trace)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ResponseEntity`.** A reply already parsed into a Java type, paired with the ChatResponse it came from. ReplyParser uses `ResponseEntity` in this file.
- **Spring AI `ChatResponse`.** The raw reply, including metadata such as usage and finish reason. ReplyParser uses `ChatResponse` in this file.
- **Spring AI `Generation`.** One generation inside a ChatResponse. The factory reads the assistant text and the finish reason from it. ReplyParser uses `Generation` in this file.
- **Spring AI `BeanOutputConverter`.** Turns a record into the JSON schema the model must fill, and parses the reply back into that record. ReplyParser uses `BeanOutputConverter` in this file.
- **Spring AI `StructuredOutputConverter`.** The parse seam a call uses after the model answers. BeanOutputConverter is the implementation for record outputs. ReplyParser uses `StructuredOutputConverter` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. ReplyParser uses `JsonMapper` in this file.

## Training

1. What is `ReplyParser` responsible for?
2. Which package-private or protected methods does `ReplyParser` declare?
3. What does the test `whenRepairsRunOutTheFailureNamesTheProblemButNeverQuotesTheReply` cover?

### Answers

1. Reads a reply as the agent's output type.
2. `converter`, `parse`.
3. `whenRepairsRunOutTheFailureNamesTheProblemButNeverQuotesTheReply` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/PackAgentBudgetTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/PackAgentBudgetTest.java): Once the three schema repairs are spent, `ReplyParser` fails the attempt as `schema-invalid`, naming the failing field without quoting the reply.
