# SpecMcpTools

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecMcpTools.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecMcpTools.java).

## The type

Which MCP tools the factory attaches. The spec harness server is not used. Every tool it exposes stays off every agent, because the catalog is written by this factory's own tools. The local Git MCP server's tools, named in `GIT`, stay off every agent. The factory calls `clone_repository` itself. `CLIENT` is `repositories_for_client`, and only the readiness judge is given it. A tool from any other MCP server is left as it is.

Package-private and protected members:

- `Set<String> GIT`: The tools `factory-git-mcp` exposes.
- `Set<String> CLIENT = Set.of("repositories_for_client")`: The tool `factory-client-mcp` exposes.
- `static boolean attach(AgentId agent, String tool)`: Whether `agent` should be given the MCP tool named `tool`.

## Training

1. What is `SpecMcpTools` responsible for?
2. Which package-private or protected methods does `SpecMcpTools` declare?
3. What does the test `theRequirementsChatGetsTheCatalogToolsAndNothingThatRunsACommand` cover?

### Answers

1. Which MCP tools the factory attaches.
2. `attach`.
3. `theRequirementsChatGetsTheCatalogToolsAndNothingThatRunsACommand` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/SpecMcpToolsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/SpecMcpToolsTest.java) is the first test of `SpecMcpTools`. It exercises the behavior named by that method: the requirements chat gets the catalog tools and nothing that runs a command. Other tests in that file: `theGitServerStaysOffEveryAgent`.
