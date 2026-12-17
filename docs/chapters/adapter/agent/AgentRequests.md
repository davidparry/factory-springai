# AgentRequests

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/AgentRequests.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/AgentRequests.java).

## The type

Builds one agent's calls: the memory pack the `MemoryComposer` fits to a model's budget, then the request carrying the tool context and the `CallTrace`. A typed reply goes through Spring AI's structured output: the format instructions, or the schema sent to the provider when the model's profile allows it, and the validation advisor, which asks the model to fix an invalid reply up to three times.

Package-private and protected members:

- `MemoryPack plan(ModelCandidate candidate, String taskInput, AgentSession session, long head, ContextSelection prior, String priorFingerprint)`: The memory pack that fits `candidate`'s budget for a call reading the board at `head`, keeping the `prior` selection while its memories are unchanged.
- `ResponseEntity<ChatResponse, O> send(ModelCandidate candidate, String user, AgentSession session, CallTrace trace)`: The final reply, and for a typed agent what Spring AI converted it to; no value for a text agent.
- `PreparedCall prepare(AgentSession session, CallTrace trace)`: One ledger for this attempt, shared by the advisor context and the tool context.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ToolCallback`, `ToolDefinition`, and `ToolMetadata`.** One tool the model may call. The factory wraps callbacks to cap results, count pack-tool calls, and trace MCP calls. MCP callbacks stay uncounted. AgentRequests uses `ToolCallback` in this file.
- **Spring AI `ChatClient`.** Sends one prompt and returns a reply, including the tool loop. This project builds one client per model an agent may run on, instead of using Spring AI's single auto-configured builder. AgentRequests uses `ChatClient` in this file.
- **Spring AI `ResponseEntity`.** A reply already parsed into a Java type, paired with the ChatResponse it came from. AgentRequests uses `ResponseEntity` in this file.
- **Spring AI `ChatResponse`.** The raw reply, including metadata such as usage and finish reason. AgentRequests uses `ChatResponse` in this file.
- **Spring AI `Generation`.** One generation inside a ChatResponse. The factory reads the assistant text and the finish reason from it. AgentRequests uses `Generation` in this file.
- **Spring AI `StructuredOutputConverter`.** The parse seam a call uses after the model answers. BeanOutputConverter is the implementation for record outputs. AgentRequests uses `StructuredOutputConverter` in this file.

## Training

1. What is `AgentRequests` responsible for?
2. Which package-private or protected methods does `AgentRequests` declare?
3. What does the test `theAdvisorContextAndTheToolContextShareOneLedger` cover?

### Answers

1. Builds one agent's calls: the memory pack the `MemoryComposer` fits to a model's budget, then the request carrying the tool context and the `CallTrace`.
2. `plan`, `send`, `prepare`.
3. `theAdvisorContextAndTheToolContextShareOneLedger` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/AgentRequestsLedgerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/AgentRequestsLedgerTest.java): `AgentRequests` puts one `ToolCallLedger` on both the advisor context and the tool context, and names the running agent on the tool context.
