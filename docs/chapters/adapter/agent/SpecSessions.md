# SpecSessions

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecSessions.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/SpecSessions.java).

## The type

The spec server of each checkout a session opens: one factory-spec-mcp process per checkout, rooted at it. An agent is given only the server's requirement and spec tools in `SpecMcpTools.SPEC` and its project reads in `SpecMcpTools.PROJECT_READS`, as `SpecMcpTools` picks them per agent, each one made with `by: automatic` by `AutomaticToolCallback`, so no agent can relay a person's approval. The factory keeps the server's client for its own calls, which write a project's tests and run them.

Public surface:

- `static SpecSessions none()`: No spec server: no tools, no writes, and no step is blocked for want of one.
- `static SpecSessions start(Supplier<String> jar, Duration idle)`: One server per checkout, started from the factory-spec-mcp jar `jar` names, and closed after `idle` without a call.
- `static SpecSessions start(Supplier<String> jar, Duration idle, StdioSpecClient.Runs runs)`: The same, with each server running its checkout's tests as `runs` says.
- `Optional<String> require(Path checkout)`: Why the catalog must not write in `checkout`, or empty when its spec server is up.
- `List<ToolCallback> tools(Path checkout)`: The spec tools an agent is given on `checkout`'s server, started the first time it is asked for.
- `Optional<McpSyncClient> client(Path checkout)`: The factory's own client on `checkout`'s server; empty when there is none or it did not start.
- `String release()`: The name and version the spec server gave in its handshake, such as `factory-spec-mcp 0.0.26`, once one started; blank before.
- `void close()`: Stops the idle check and closes every server.

Nested interface `SpecSessions.Opener`: Starts the spec server rooted at one checkout; `null` when there is none to start.

- `McpSyncClient open(Path checkout)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. `SpecSessions.client` uses `McpSyncClient`.
- **Spring AI `ToolContext`.** Values carried into a tool call and kept out of the prompt. The factory puts the work id, the slices the agent reads, its long-term scope, the agent id and the attempt's tool-call and MCP ledgers here. FactoryMcpMetaConverter copies only the agent id and the call's id into MCP params._meta. SpecSessions uses `ToolContext` in this file.
- **Spring AI `ToolCallback`, `ToolDefinition`, and `ToolMetadata`.** One tool the model may call. The factory wraps callbacks to cap results, count pack-tool calls, and trace MCP calls. MCP callbacks stay uncounted. `SpecSessions.tools` uses `ToolCallback`.
- **Spring AI `ToolExecutionException`.** A tool call that failed, with the tool's definition and its cause. Unless Spring AI is set to throw, the cause's message goes back to the model as the tool's result, so an agent whose checkout's spec server could not start is told why. SpecSessions uses `ToolExecutionException` in this file.

## Training

1. What is `SpecSessions` responsible for?
2. Which methods does `SpecSessions` expose?
3. What does the test `onlyTheRequirementAndSpecToolsAreGivenAndEachCallIsAutomatic` cover?

### Answers

1. The spec server of each checkout a session opens: one factory-spec-mcp process per checkout, rooted at it.
2. `none`, `start`, `require`, `tools`, `client`, `release`, `close`.
3. `onlyTheRequirementAndSpecToolsAreGivenAndEachCallIsAutomatic` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/SpecSessionsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/SpecSessionsTest.java) is the first test of `SpecSessions`. It exercises the behavior named by that method: only the requirement and spec tools are given and each call is automatic. Other tests in that file: `aServerThatDoesNotStartBlocksWithItsReason`, `aServerThatFailsWithoutAReasonIsNamedByItsCheckout`, `aServerWhoseToolsCannotBeListedIsClosedAndBlocks`, `noServerStartsNothingAndBlocksNothing`, `aServerIsStartedOncePerCheckout`, `theReleaseIsTheNameAndVersionTheServerGaveOnceOneStarted`, `aServerIdleForThePeriodIsClosedAndStartedAgainOnTheNextCall`, `aToolGivenBeforeItsServerClosedReachesTheServerRunningAtTheCall`, `aToolWhoseServerCannotStartAgainTellsTheModelWhy`, `aToolTheServerNoLongerOffersOnceStartedAgainTellsTheModelSo`, `closingTheSessionsClosesEveryServer`, `startedSessionsLookForTheJarOnlyWhenACheckoutAsksAndStopTheirIdleCheckWhenClosed`.
