# SpecMcpTools

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecMcpTools.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecMcpTools.java).

## The type

Which tools of the spec harness MCP server the factory attaches. The server itself still exposes every tool. The requirements chat, the readiness agent, gets the ones that write and check `requirements/requirements.json`. The rest of that server, including the tools that run tests and commands, stays off every agent. The local Git MCP server's tools, named in `GIT`, stay off every agent too. A tool from any other MCP server is left as it is.

Package-private and protected members:

- `Set<String> CATALOG`: The tools that record a requirement and check it against the catalog format.
- `Set<String> GIT`: The tools `factory-git-mcp` exposes.
- `static boolean attach(AgentId agent, String tool)`: Whether `agent` should be given the MCP tool named `tool`.

## Training

1. What is `SpecMcpTools` responsible for?
2. Which package-private or protected methods does `SpecMcpTools` declare?
3. What does the test `theRequirementsChatGetsTheCatalogToolsAndNothingThatRunsACommand` cover?

### Answers

1. Which tools of the spec harness MCP server the factory attaches.
2. `attach`.
3. `theRequirementsChatGetsTheCatalogToolsAndNothingThatRunsACommand` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/SpecMcpToolsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/SpecMcpToolsTest.java) is the first test of `SpecMcpTools`. It exercises the behavior named by that method: the requirements chat gets the catalog tools and nothing that runs a command. Other tests in that file: `theGitServerStaysOffEveryAgent`.
