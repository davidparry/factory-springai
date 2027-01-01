# PackAgent

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/PackAgent.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/PackAgent.java).

## The type

The `Agent` an agent pack describes, on Spring AI's `ChatClient`: it reads the board's head, has the agent's models answer, verifies the answer, writes the gated memories and then reports each rule of the output guard that corrected the answer, and the output it kept. An answer the output guard refuses is reported as a guardrail violation under the guard's rule. `AgentRequests` builds each call, `ModelFailover` moves it between the agent's models, `ReplyParser` reads the reply and `BoardWriter` records it.

Public surface:

- `PackAgent(AgentSpec<I, O> spec, List<ModelCandidate> candidates, MemoryStore memory, MemoryCodec codec, JsonMapper json, AgentRuntime runtime)`: `candidates` are the agent's models in its configured order, the primary first.
- `AgentId id()`
- `Class<I> inputType()`
- `Class<O> outputType()`
- `O run(I input, AgentSession session)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `BeanOutputConverter`.** Turns a record into the JSON schema the model must fill, and parses the reply back into that record. PackAgent uses `BeanOutputConverter` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. The `PackAgent` constructor takes `JsonMapper`.

## Training

1. What is `PackAgent` responsible for?
2. Which methods does `PackAgent` expose?
3. What does the test `aFactoryRecordedReplyIsNotWrittenAndARejectedEvidenceCheckFailsTheCall` cover?

### Answers

1. The `Agent` an agent pack describes, on Spring AI's `ChatClient`: it reads the board's head, has the agent's models answer, verifies the answer, writes the gated memories and then reports each rule of the output guard that corrected the answer, and the output it kept.
2. `id`, `inputType`, `outputType`, `run`.
3. `aFactoryRecordedReplyIsNotWrittenAndARejectedEvidenceCheckFailsTheCall` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/PackAgentTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/PackAgentTest.java) is the first test of `PackAgent`. It exercises the behavior named by that method: a factory recorded reply is not written and a rejected evidence check fails the call. Other tests in that file: `mapsTypedInputOntoTheUserMessageAndStructuredOutputOntoTheReturnType`, `aReadinessPassReceivesTheCheckoutTools`, `stringOutputIsTheRawCompletion`, `aTextAgentWhoseReplyHasNoTextFailsAsEmptyOutput`, `aModelThatReturnsNoResponseFailsTheAttempt`, `drawsNamedMemoriesIntoTheUserMessageAndWritesTheGuardedOutput`, `evidenceGatedAgentsReturnTheirCandidateWithoutPublishingMemories`, `aWriteToTheSameWorkDuringTheCallRefusesTheAgentsWrite`, `theGuardSeesTheBoardIncludingSlicesThePromptNeverDrew`, `eachRuleThatCorrectedTheAnswerIsReportedWithTheModelThatGaveIt`, `aCorrectionIsNotReportedWhenTheBoardRefusesTheWrite`, `anAnswerTheGuardRefusesIsAGuardrailViolationUnderItsRuleAndIsNotWritten`.
