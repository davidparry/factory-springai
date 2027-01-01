# AgentSpec

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentSpec.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentSpec.java).

## The type

Runtime recipe: a loaded `AgentPack` joined to an `AgentBinding`, so the pack's policy travels with the binding's types, user message and output guard.

Public surface:

- `AgentSpec(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools, List<MemoryRead> reads, List<MemoryId> writeMemories, Class<I> inputType, Class<O> outputType, Function<I, String> userMessage, OutputGuard<O> guard, LongTermReference longTerm, LlmOptions llm, ToolContract toolContract, AgentContract contract, EpisodesReference episodes, CompiledProfile profile, List<String> mcpTools, AgentOptions<I, O> options)`
- `AgentSpec(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools, List<MemoryRead> reads, List<MemoryId> writeMemories, Class<I> inputType, Class<O> outputType, Function<I, String> userMessage, OutputGuard<O> guard, LongTermReference longTerm, LlmOptions llm, ToolContract toolContract, AgentContract contract, EpisodesReference episodes, CompiledProfile profile, List<String> mcpTools)`: A spec with the default options.
- `AgentSpec(AgentId id, ModelRole modelRole, String systemPrompt, List<Skill> skills, List<ToolId> tools, List<MemoryRead> reads, List<MemoryId> writeMemories, Class<I> inputType, Class<O> outputType, Function<I, String> userMessage, OutputGuard<O> guard, LongTermReference longTerm, LlmOptions llm, ToolContract toolContract, AgentContract contract, EpisodesReference episodes, CompiledProfile profile)`: A spec without `mcp-tools`.
- `static <I, O> AgentSpec<I, O> compose(AgentPack pack, AgentBinding<I, O> binding)`: Joins `pack` to `binding`, failing when their ids differ.
- `String composedSystemPrompt()`: System prompt plus every skill body, in spec order, then the profile's instructions for this agent.
- `static <I, O> Builder<I, O> of(AgentId id, Class<I> inputType, Class<O> outputType)`

Nested class `AgentSpec.Builder`:

- `Builder<I, O> modelRole(ModelRole modelRole)`
- `Builder<I, O> systemPrompt(String systemPrompt)`
- `Builder<I, O> skills(Skill... skills)`
- `Builder<I, O> tools(ToolId... tools)`
- `Builder<I, O> readMemories(MemoryId... memories)`: Slices whose newest visible entry the prompt draws.
- `Builder<I, O> readAllMemories(MemoryId... memories)`: Slices whose every visible entry the prompt draws, oldest first, after the latest reads.
- `Builder<I, O> reads(MemoryRead... reads)`: Reads with their priorities and orders, in this order; replaces `readMemories` and `readAllMemories`.
- `Builder<I, O> writeMemories(MemoryId... memories)`
- `Builder<I, O> userMessage(Function<I, String> userMessage)`
- `Builder<I, O> guard(OutputGuard<O> guard)`
- `Builder<I, O> longTerm(LongTermReference longTerm)`
- `Builder<I, O> llm(LlmOptions llm)`
- `Builder<I, O> toolContract(ToolContract toolContract)`
- `Builder<I, O> contract(AgentContract contract)`
- `Builder<I, O> episodes(EpisodesReference episodes)`
- `Builder<I, O> mcpTools(String... mcpTools)`: MCP tools from a server other than the factory's own that this agent may call.
- `Builder<I, O> options(AgentOptions<I, O> options)`
- `AgentSpec<I, O> build()`

## Training

1. What is `AgentSpec` responsible for?
2. Which methods does `AgentSpec` expose?
3. What does the test `composeJoinsAPackToAJavaBinding` cover?

### Answers

1. Runtime recipe: a loaded `AgentPack` joined to an `AgentBinding`, so the pack's policy travels with the binding's types, user message and output guard.
2. `compose`, `composedSystemPrompt`, `of`.
3. `composeJoinsAPackToAJavaBinding` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentSpecTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentSpecTest.java): `AgentSpec.compose` takes the model role from the `AgentPack` and the user message and guard from the `AgentBinding`; a pack without an `llm` block asks nothing of its model. Other tests in that file: `composesSkillsIntoTheSystemPromptInOrder`, `composeCarriesThePacksModelSettings`, `aPackCannotBeBoundToAnotherAgent`, `aSpecThatListsNothingHasNoSkillsToolsReadsWritesToolContractOrProfile`, `composeCarriesThePacksContractEpisodesAndProfileSoBothPromptsAreTheSame`, `theBuilderCarriesTheContractAndEpisodesItIsGiven`, `theBuilderCarriesTheModelSettingsItIsGiven`, `composeAndTheBuilderCarryThePacksMcpTools`, `latestReadsComeBeforeAllReadsAndASliceIsReadOnlyOnce`, `aSpecWithoutSkillsIsJustTheSystemPrompt`, `rejectsABlankPromptDuplicateToolsAndDuplicateSkills`, `agentIdsAreTrimmedValueObjects`.
