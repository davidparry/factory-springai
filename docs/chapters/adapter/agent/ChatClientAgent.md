# ChatClientAgent

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/ChatClientAgent.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/ChatClientAgent.java).

## The type

The `Agent` connector on Spring AI's `ChatClient`: it reads the board's head, has the agent's models answer, verifies the answer and writes the gated memories. `AgentRequests` builds each call, `ModelFailover` moves it between the agent's models, `ReplyParser` reads the reply and `BoardWriter` records it.

Public surface:

- `ChatClientAgent(AgentSpec<I, O> spec, List<ModelCandidate> candidates, MemoryStore memory, MemoryCodec codec, JsonMapper json, AgentRuntime runtime)`: `candidates` are the agent's models in its configured order, the primary first.
- `AgentId id()`
- `Class<I> inputType()`
- `Class<O> outputType()`
- `O run(I input, AgentSession session)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `BeanOutputConverter`.** Turns a record into the JSON schema the model must fill, and parses the reply back into that record. ChatClientAgent uses `BeanOutputConverter` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. The `ChatClientAgent` constructor takes `JsonMapper`.

## Training

1. What is `ChatClientAgent` responsible for?
2. Which methods does `ChatClientAgent` expose?
3. What does the test `mapsTypedInputOntoTheUserMessageAndStructuredOutputOntoTheReturnType` cover?

### Answers

1. The `Agent` connector on Spring AI's `ChatClient`: it reads the board's head, has the agent's models answer, verifies the answer and writes the gated memories.
2. `id`, `inputType`, `outputType`, `run`.
3. `mapsTypedInputOntoTheUserMessageAndStructuredOutputOntoTheReturnType` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/ChatClientAgentTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/ChatClientAgentTest.java) is the first test of `ChatClientAgent`. It exercises the behavior named by that method: maps typed input onto the user message and structured output onto the return type. Other tests in that file: `stringOutputIsTheRawCompletion`, `aTextAgentWhoseReplyHasNoTextFailsAsEmptyOutput`, `drawsNamedMemoriesIntoTheUserMessageAndWritesTheGuardedOutput`, `aWriteToTheSameWorkDuringTheCallRefusesTheAgentsWrite`, `theGuardSeesTheBoardIncludingSlicesThePromptNeverDrew`.
