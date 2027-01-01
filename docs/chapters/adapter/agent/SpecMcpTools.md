# SpecMcpTools

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecMcpTools.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecMcpTools.java).

## The type

Which MCP tools the factory attaches. The spec tools are those of the spec server, factory-spec-mcp, ported from the Rust spec-driven tool this factory's catalog was first modelled after: they read and write the requirements and the specs of the project the server is rooted at, across every requirements file that project holds and the files they include, and they keep that structure and how the requirements connect. The catalog and design agents, which work from the requirements, are given the requirement reads, `SPEC_READS`. The factory writes the catalog's reply and the technical requirements through the same server, so the write tools, `SPEC_WRITES`, stay off every agent. The testing agents and the two architecture reviews are given the requirement reads and the project reads, `PROJECT_READS`, and never a write: the factory writes the setup, scenarios, tests, stubs and methods, and runs the tests, itself, so no agent can fake a red run and every write can be taken back, and a review only judges what the steps before it wrote. The unit step, which places the stubs and methods its tests call among the code that is there, and the reviews, which judge where the components, the tasks and the code went, are also given the source reads, `SOURCE_READS`. Nothing makes an agent call them. `COMMAND` stays off every agent: a command could write the catalog around the server. Every call an agent makes is `by: automatic` (`AutomaticToolCallback`), so the server's review decides what it accepts, and no agent can mark a requirement accepted by a person or confirm an ask. Nor can an agent record a request of its own words as an ask through `requirement_ask`: the factory records the person's request as the ask before the catalog step, and the factory writes under it. Nor can it add a file to the catalog through `include_add`, which the factory calls itself. The architecture survey works from the index it is given and the readiness judge from the document in its message, and neither is given the spec tools: their prompts call for no such tool, and the schemas would spend the window their input needs. The tools that write a project's tests and build or run its tests, and the Rust tool's that run or generate code or read a diff, stay off every agent. The local Git MCP server's tools, named in `GIT`, stay off every agent. The factory calls `clone_repository` itself. `CLIENT` is `repositories_for_client`, and only the readiness judge is given it. Delivery is stricter: the developer and final architecture reviewer receive only scoped spec, project and source reads; the validator judges the applied diff and the reviewed tests without tools. A tool from any other MCP server is given only when the agent's pack lists it under `mcp-tools`, and a factory-only tool stays denied even then. A later agent such as `quality.judge` or `security.review` is added to the sets below, not to a default that would give it every unknown tool.

Package-private and protected members:

- `Set<String> GIT`: The tools `factory-git-mcp` exposes.
- `Set<String> CLIENT = Set.of("repositories_for_client")`: The tool `factory-client-mcp` exposes.
- `Set<String> SPEC_READS`: The spec server's tools that read the requirements and specs, and judge them without writing.
- `Set<String> SPEC_WRITES`: The spec server's tools that write the requirements.
- `Set<String> SPEC = union(SPEC_READS, SPEC_WRITES)`: The spec server's requirement and spec tools: reading every requirement and spec, and writing them.
- `Set<String> PROJECT_READS`: The spec server's tools that read how the project builds and tests: its root, its units and their test setup, the steps no step definition matches, and the phase its test runs left.
- `Set<String> SOURCE_READS = Set.of( "source_outline", "source_read")`: The spec server's tools that read a unit's source code: an outline of how it is organized, with the conventions of its languages and frameworks, and lines of one of its files.
- `String SECURITY_INSPECT = "security_inspect"`: The spec server's deterministic security scan.
- `Set<AgentId> SPEC_READERS`: The agents given `SPEC_READS` before delivery: the catalog and design agents, which work from the requirements, and the testing agents and the two architecture reviews.
- `Set<AgentId> READERS`: The agents that write a project's tests, the review that reads them, and the review that reads the design before it is written, which read the requirements and the project and write neither.
- `Set<AgentId> SOURCE_READERS`: The agents given `SOURCE_READS`: the unit step, which decides where new code goes among the code there, the review, which judges where it went, and the design review, which judges where the components and the tasks go before any code is written.
- `String COMMAND = "run_command"`: A command tool a server may offer.
- `static boolean spec(String tool)`: Whether `tool` is one of the spec server's tools an agent may be given: a requirement, spec, project or source tool.
- `static boolean attach(AgentId agent, String tool)`: Whether `agent` should be given the MCP tool named `tool`, with no pack listing.
- `static boolean attach(AgentId agent, String tool, Collection<String> listed)`: Whether `agent` should be given the MCP tool named `tool`.

## Training

1. What is `SpecMcpTools` responsible for?
2. Which package-private or protected methods does `SpecMcpTools` declare?
3. What does the test `everyAgentThatWorksFromTheRequirementsGetsTheSpecServersReads` cover?

### Answers

1. Which MCP tools the factory attaches.
2. `spec`, `attach`.
3. `everyAgentThatWorksFromTheRequirementsGetsTheSpecServersReads` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/SpecMcpToolsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/SpecMcpToolsTest.java) is the first test of `SpecMcpTools`. It exercises the behavior named by that method: every agent that works from the requirements gets the spec servers reads. Other tests in that file: `noAgentRunsACommand`, `nothingThatWritesTestsOrRunsOrGeneratesCodeIsGivenToAnyAgent`, `theTestingAgentsAndTheReviewsReadTheRequirementsAndTheProjectAndWriteNeither`, `onlyTheTestingAgentsAndTheReviewsReadTheProject`, `onlyTheUnitStepAndTheReviewsReadTheSourceCode`, `theFactorysOwnIncludeIsGivenToNoAgent`, `theGitServerStaysOffEveryAgent`, `anUnknownToolIsDeniedUnlessThePackListsIt`, `deliveryAllowsOnlyScopedReadsAndTheDecisionAndBuildGetNoTools`, `securityReviewGetsTheDeliveryReadsAndTheScanAndTheJudgesGetNone`.
