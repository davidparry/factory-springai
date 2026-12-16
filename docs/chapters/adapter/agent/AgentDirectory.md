# AgentDirectory

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/AgentDirectory.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/AgentDirectory.java).

## The type

What every agent is made of, for someone looking at a run: the pack's model role, scope, prompt, skills, tools and memory slices, the Java guard that checks its output, the MCP tools `SpecMcpTools` gives it out of the servers this process is connected to, and the session command server, which only the agents without the spec tools are given.

Annotations: `@Component`.

Public surface:

- `AgentDirectory(ClasspathAgentPackLoader packs, List<AgentBinding<?, ?>> bindings, ObjectProvider<List<McpSyncClient>> clients)`
- `AgentDirectory(ClasspathAgentPackLoader packs, List<AgentBinding<?, ?>> bindings, List<McpSyncClient> clients)`: The same directory from lists already in hand, for a caller that is not Spring.
- `Directory read()`: Every pack on the classpath and every MCP server that answered, in pack and bean order.

Nested record `AgentDirectory.Directory`: Every agent this factory knows and every MCP server it is connected to.

- `Directory(List<AgentView> agents, List<ServerView> servers)`

Nested record `AgentDirectory.AgentView`: One agent: what its pack asks of its model and its memory, and what the Java side adds.

- `AgentView(String id, String modelRole, String scope, String systemPrompt, List<SkillView> skills, List<String> tools, List<ReadView> reads, List<String> writes, String longTermTopic, boolean memorySearch, String guard, boolean improvement, List<String> mcpTools)`

Nested record `AgentDirectory.SkillView`: One skill, as it is appended to the agent's system prompt.

- `SkillView(String id, String title, String body)`

Nested record `AgentDirectory.ReadView`: One slice the agent draws into its prompt, how much of it and how much it matters.

- `ReadView(String slice, String mode, String priority)`

Nested record `AgentDirectory.ServerView`: One MCP server this process is connected to, and the tools it offers.

- `ServerView(String name, String version, List<String> tools)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. The `AgentDirectory` constructor takes `ObjectProvider`.
- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. The `AgentDirectory` constructor takes `McpSyncClient`.

## Training

1. What is `AgentDirectory` responsible for?
2. Which methods does `AgentDirectory` expose?
3. What does the test `everyPackOnTheClasspathIsReadWithItsPromptSkillsAndMemory` cover?

### Answers

1. What every agent is made of, for someone looking at a run: the pack's model role, scope, prompt, skills, tools and memory slices, the Java guard that checks its output, the MCP tools `SpecMcpTools` gives it out of the servers this process is connected to, and the session command server, which only the agents without the spec tools are given.
2. `read`.
3. `everyPackOnTheClasspathIsReadWithItsPromptSkillsAndMemory` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/AgentDirectoryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/AgentDirectoryTest.java) is the first test of `AgentDirectory`. It exercises the behavior named by that method: every pack on the classpath is read with its prompt skills and memory. Other tests in that file: `theGuardIsNamedOnlyWhenOneCorrectsTheOutput`, `theToolsOfEveryConnectedServerAreListedAndGivenToTheAgentsAllowedThem`, `aServerThatIsNotUpIsLeftOutAndTheDirectoryIsReadOnce`, `theSpringListBeanHoldsTheClientsAndANullListIsSkipped`.
