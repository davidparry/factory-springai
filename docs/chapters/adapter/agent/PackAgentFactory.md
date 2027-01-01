# PackAgentFactory

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/PackAgentFactory.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/PackAgentFactory.java).

## The type

Turns an `AgentSpec` into a `PackAgent`: a model client for each model the agent may run on, plus the board and its codec.

Annotations: `@Component`.

Public surface:

- `void gate(OutputGate gate)`: The gate every agent created from now on passes its output through.
- `<I, O> Agent<I, O> create(AgentSpec<I, O> spec, MemorySelector selector)`: The agent for `spec`, with its pack tools and the MCP tools `SpecMcpTools` keeps, including those the pack lists under `mcp-tools`, on each of its models it fits; `selector` chooses its memory when more is eligible than its budget holds.
- `void requireKnownAgents(Collection<AgentId> agents)`: Fails when `factory.models.agents` overrides, or `factory.models.agent-cost-budgets` limits, an agent that no pack defines.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. PackAgentFactory uses `Logger` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. PackAgentFactory uses `ObjectProvider` in this file.
- **Spring AI `ChatClient`.** Sends one prompt and returns a reply, including the tool loop. This project builds one client per model an agent may run on, instead of using Spring AI's single auto-configured builder. PackAgentFactory uses `ChatClient` in this file.
- **Spring AI `Advisor`.** The list of hooks attached to a ChatClient. The factory passes one list so a second call does not replace the first. PackAgentFactory uses `Advisor` in this file.
- **Spring AI `BeanOutputConverter`.** Turns a record into the JSON schema the model must fill, and parses the reply back into that record. PackAgentFactory uses `BeanOutputConverter` in this file.
- **Spring AI `SyncMcpToolCallbackProvider`.** Exposes MCP tools as ToolCallbacks. Those callbacks are not counted toward a pack's tool-minimum contract. PackAgentFactory uses `SyncMcpToolCallbackProvider` in this file.
- **Spring AI `ToolCallbacks`.** Builds ToolCallback instances from objects whose methods are annotated with @Tool. PackAgentFactory uses `ToolCallbacks` in this file.
- **Spring AI `ToolCallback`, `ToolDefinition`, and `ToolMetadata`.** One tool the model may call. The factory wraps callbacks to cap results, count pack-tool calls, and trace MCP calls. MCP callbacks stay uncounted. PackAgentFactory uses `ToolCallback` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. PackAgentFactory uses `JsonMapper` in this file.

## Training

1. What is `PackAgentFactory` responsible for?
2. Which methods does `PackAgentFactory` expose?
3. What does the test `refusesToComposeAnAgentThatNamesAToolNobodyBound` cover?

### Answers

1. Turns an `AgentSpec` into a `PackAgent`: a model client for each model the agent may run on, plus the board and its codec.
2. `gate`, `create`, `requireKnownAgents`.
3. `refusesToComposeAnAgentThatNamesAToolNobodyBound` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/PackAgentFactoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/PackAgentFactoryTest.java) is the first test of `PackAgentFactory`. It exercises the behavior named by that method: refuses to compose an agent that names a tool nobody bound. Other tests in that file: `theFixedCostIsTheSystemPromptPlusTheOutputFormat`, `aProfilesInstructionsAreCountedOnceAsPartOfTheSystemPrompt`, `toolsAddTheirSchemasAndReserveRoomForTheirResults`, `anAgentThatCannotFitItsModelFailsAtComposition`, `aFallbackTheAgentCannotFitIsLeftOutWhileItsOwnModelMustFit`, `anAgentCostBudgetMustNameAKnownAgentAModelItRunsOnAndALimitOneRequestFits`, `anUnregisteredToolReplyIsRepairableAndDoesNotReachTheToolLoop`, `aCallPastAPackToolsMaximumIsAnsweredAndReportedWithItsModel`, `aToolResultTheScreenRefusesIsWithheldFromTheModelAndCountedOnItsToolAndModel`, `noAgentIsOfferedACommandAndAnUnknownToolIsGivenOnlyWhenThePackListsIt`, `theCanaryJudgesTheGoldenCasesOnABoardOfItsOwnThatOnlyItHears`, `aModelTheCanaryDroppedJudgesNoRunButTheCanaryStillChecksIt`, `aSpecToolFromAServerForTheWholeFactoryIsNotGivenAndNeitherIsOneThatRunsCode`, `nativeStructuredOutputSendsNoFormatInstructions`, `aComputedSpecNeedsNoModelAndANullGateIsRefused`.
