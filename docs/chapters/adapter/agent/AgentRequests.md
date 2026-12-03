# AgentRequests

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/AgentRequests.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/AgentRequests.java).

## The type

Builds one agent's calls: the memory that fits a model's budget, then the request carrying the tool context and the `CallTrace`. A typed reply goes through Spring AI's structured output: the format instructions, or the schema sent to the provider when the model's profile allows it, and the validation advisor, which asks the model to fix an invalid reply up to three times.

Package-private and protected members:

- `int VALIDATION_ORDER = ToolCallingAdvisor.DEFAULT_ORDER - 2`: Outside the tool loop, so the validator reads the reply the loop ends with.
- `ContextPlan plan(ModelCandidate candidate, String taskInput, AgentSession session, ContextSelection prior, String priorFingerprint)`: What fits `candidate`'s budget, keeping the `prior` selection while its memories are unchanged.
- `ResponseEntity<ChatResponse, O> send(ModelCandidate candidate, String user, AgentSession session, CallTrace trace)`: The final reply, and for a typed agent what Spring AI converted it to; no value for a text agent.
- `PreparedCall prepare(AgentSession session, CallTrace trace)`: One ledger for this attempt, shared by the advisor context and the tool context.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ChatClient`.** Sends one prompt and returns a reply, including the tool loop. This project builds one client per model an agent may run on, instead of using Spring AI's single auto-configured builder. AgentRequests uses `ChatClient` in this file.
- **Spring AI `ChatClientRequest` and `ChatClientResponse`.** The objects an advisor sees for one call: the outgoing prompt and the incoming reply. AgentRequests uses `ChatClientRequest` in this file.
- **Spring AI `ResponseEntity`.** A reply already parsed into a Java type, paired with the ChatResponse it came from. AgentRequests uses `ResponseEntity` in this file.
- **Spring AI `StructuredOutputValidationAdvisor`.** Checks a typed reply against its JSON schema and asks the model to fix an invalid one, up to three times. AgentRequests places it outside the tool loop, so it reads the reply the loop ends with. AgentRequests uses `StructuredOutputValidationAdvisor` in this file.
- **Spring AI `ToolCallingAdvisor`.** Runs the model's tool loop. GuardedChatClientFactory hands Spring AI's auto-configured builder for it to every ChatClient it builds. A contract advisor sits at a higher order so its after-step runs once the tool rounds return. AgentRequests uses `ToolCallingAdvisor` in this file.
- **Spring AI `CallAdvisor` and `CallAdvisorChain`.** A hook around one model call. adviseCall sees the request, calls chain.nextCall to continue, then sees the response. The chain is not a functional interface, so a test supplies an object. AgentRequests uses `CallAdvisor` in this file.
- **Spring AI `ChatResponse`.** The raw reply, including metadata such as usage and finish reason. AgentRequests uses `ChatResponse` in this file.
- **Spring AI `Generation`.** One generation inside a ChatResponse. The factory reads the assistant text and the finish reason from it. AgentRequests uses `Generation` in this file.
- **Spring AI `StructuredOutputConverter`.** The parse seam a call uses after the model answers. BeanOutputConverter is the implementation for record outputs. AgentRequests uses `StructuredOutputConverter` in this file.

## Training

1. What is `AgentRequests` responsible for?
2. Which package-private or protected methods does `AgentRequests` declare?
3. What does the test `theAdvisorContextAndTheToolContextShareOneLedger` cover?

### Answers

1. Builds one agent's calls: the memory that fits a model's budget, then the request carrying the tool context and the `CallTrace`.
2. `plan`, `send`, `prepare`.
3. `theAdvisorContextAndTheToolContextShareOneLedger` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/AgentRequestsLedgerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/AgentRequestsLedgerTest.java): `AgentRequests` puts one `ToolCallLedger` on both the advisor context and the tool context, and names the running agent on the tool context.
