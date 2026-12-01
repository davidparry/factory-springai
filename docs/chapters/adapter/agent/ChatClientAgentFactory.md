# ChatClientAgentFactory

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/ChatClientAgentFactory.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/ChatClientAgentFactory.java).

## The type

Turns an `AgentSpec` into a `ChatClientAgent`: a model client for each model the agent may run on, plus the board and its codec.

Annotations: `@Component`.

Public surface:

- `<I, O> Agent<I, O> create(AgentSpec<I, O> spec, MemorySelector selector)`: The agent for `spec`, with its pack tools and every MCP tool, on each of its models it fits; `selector` chooses its memory when more is eligible than its budget holds.
- `void requireKnownAgents(Collection<AgentId> agents)`: Fails when `factory.models.agents` overrides, or `factory.models.agent-cost-budgets` limits, an agent that no pack defines.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. ChatClientAgentFactory uses `Logger` in this file.
- **Spring AI `ChatClient`.** Sends one prompt and returns a reply, including the tool loop. This project builds one client per model an agent may run on, instead of using Spring AI's single auto-configured builder. ChatClientAgentFactory uses `ChatClient` in this file.
- **Spring AI `Advisor`.** The list of hooks attached to a ChatClient. The factory passes one list so a second call does not replace the first. ChatClientAgentFactory uses `Advisor` in this file.
- **Spring AI `BeanOutputConverter`.** Turns a record into the JSON schema the model must fill, and parses the reply back into that record. ChatClientAgentFactory uses `BeanOutputConverter` in this file.
- **Spring AI `SyncMcpToolCallbackProvider`.** Exposes MCP tools as ToolCallbacks. Those callbacks are not counted toward a pack's tool-minimum contract. ChatClientAgentFactory uses `SyncMcpToolCallbackProvider` in this file.
- **Spring AI `ToolCallbacks`.** Builds ToolCallback instances from objects whose methods are annotated with @Tool. ChatClientAgentFactory uses `ToolCallbacks` in this file.
- **Spring AI `ToolCallback`, `ToolDefinition`, and `ToolMetadata`.** One tool the model may call. The factory wraps callbacks to cap results, count pack-tool calls, and trace MCP calls. MCP callbacks stay uncounted. ChatClientAgentFactory uses `ToolCallback` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ChatClientAgentFactory uses `Component` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. ChatClientAgentFactory uses `JsonMapper` in this file.

## Training

1. What is `ChatClientAgentFactory` responsible for?
2. Which methods does `ChatClientAgentFactory` expose?
3. What does the test `refusesToComposeAnAgentThatNamesAToolNobodyBound` cover?

### Answers

1. Turns an `AgentSpec` into a `ChatClientAgent`: a model client for each model the agent may run on, plus the board and its codec.
2. `create`, `requireKnownAgents`.
3. `refusesToComposeAnAgentThatNamesAToolNobodyBound` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/ChatClientAgentFactoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/ChatClientAgentFactoryTest.java) is the first test of `ChatClientAgentFactory`. It exercises the behavior named by that method: refuses to compose an agent that names a tool nobody bound. Other tests in that file: `theFixedCostIsTheSystemPromptPlusTheOutputFormat`, `toolsAddTheirSchemasAndReserveRoomForTheirResults`, `anAgentThatCannotFitItsModelFailsAtComposition`, `aFallbackTheAgentCannotFitIsLeftOutWhileItsOwnModelMustFit`, `anAgentCostBudgetMustNameAKnownAgentAModelItRunsOnAndALimitOneRequestFits`, `nativeStructuredOutputSendsNoFormatInstructions`.
