# SpecMcpTools

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecMcpTools.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecMcpTools.java).

## The type

Which MCP tools the factory attaches. The spec tools are those of the spec server, factory-spec-mcp, ported from the Rust spec-driven tool this factory's catalog was first modelled after: they read and write the requirements and the specs of the project the server is rooted at, across every requirements file that project holds and the files they include, and they keep that structure and how the requirements connect. The catalog and design agents, which work from the requirements, are given them for reading and for writing. Nothing makes an agent call them. An agent given them is not given the session command tool, `COMMAND`, whose commands could write the catalog around the server; the survey and the judge keep it. Every call an agent makes is `by: automatic` (`AutomaticToolCallback`), so the server's review decides what it accepts, and no agent can mark a requirement accepted by a person or confirm an ask. Nor can an agent record a request of its own words as an ask through `requirement_ask`: the factory records the person's request as the ask before the catalog step, and an agent writes under it. Nor can it add a file to the catalog through `include_add`, which the factory calls itself. The architecture survey works from the index it is given and the readiness judge from the document in its message, and neither is given them: their prompts call for no such tool, and the schemas would spend the window their input needs. The Rust tool's tools that run or generate code and tests, which factory-spec-mcp does not serve, stay off every agent, as do its project and diff tools. The local Git MCP server's tools, named in `GIT`, stay off every agent. The factory calls `clone_repository` itself. `CLIENT` is `repositories_for_client`, and only the readiness judge is given it. A tool from any other MCP server is left as it is.

Package-private and protected members:

- `Set<String> GIT`: The tools `factory-git-mcp` exposes.
- `Set<String> CLIENT = Set.of("repositories_for_client")`: The tool `factory-client-mcp` exposes.
- `Set<String> SPEC`: The spec server's requirement and spec tools: reading every requirement and spec, and writing them.
- `String COMMAND = "run_command"`: The session command server's tool.
- `static boolean spec(String tool)`: Whether `tool` is one of the spec server's requirement and spec tools.
- `static boolean attach(AgentId agent, String tool)`: Whether `agent` should be given the MCP tool named `tool`.
- `static boolean specAgent(AgentId agent)`: Whether `agent` is given the spec tools at all: not the survey, and not the judge.

## Training

1. What is `SpecMcpTools` responsible for?
2. Which package-private or protected methods does `SpecMcpTools` declare?
3. What does the test `everyAgentThatWorksFromTheRequirementsGetsTheSpecServersTools` cover?

### Answers

1. Which MCP tools the factory attaches.
2. `spec`, `attach`, `specAgent`.
3. `everyAgentThatWorksFromTheRequirementsGetsTheSpecServersTools` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/SpecMcpToolsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/SpecMcpToolsTest.java) is the first test of `SpecMcpTools`. It exercises the behavior named by that method: every agent that works from the requirements gets the spec servers tools. Other tests in that file: `onlyAnAgentWithoutTheSpecToolsCanRunACommand`, `nothingThatRunsOrGeneratesCodeIsGivenToAnyAgent`, `theFactorysOwnIncludeIsGivenToNoAgent`, `theGitServerStaysOffEveryAgent`, `aToolFromAnyOtherServerIsLeftAsItIs`.
