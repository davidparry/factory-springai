# StdioSpecClient

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/StdioSpecClient.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/StdioSpecClient.java).

## The type

Starts one spec server for one checkout: the factory-spec-mcp jar, on the java of the JVM the factory runs on, with `SPEC_MCP_ROOT` at that checkout, so the server reads and writes the requirements of that project, in every requirements file it holds and the files they include. Its JVM gets a small heap and a quick compiler, which a catalog needs and which leave the factory's own memory alone. The process is not shared with another checkout, the way the session command server is not shared with another session.

Public surface:

- `StdioSpecClient(Supplier<String> jar, Runs runs)`
- `McpSyncClient open(Path directory)`: The client of the server rooted at the checkout at `directory`, once it has started.

Nested record `StdioSpecClient.Runs`: Whether a spec server may run its checkout's tests on this host, and how long one run may take before it is stopped with every process it started: four minutes unless `timeout` names a positive duration.

- `Runs(boolean enabled, Duration timeout)`
- `Runs OFF = new Runs(false, TIMEOUT)`: No test runs.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. `StdioSpecClient.open` uses `McpSyncClient`.
- **Spring AI `SyncMcpToolCallbackProvider`.** Exposes MCP tools as ToolCallbacks. Those callbacks are not counted toward a pack's tool-minimum contract. StdioSpecClient uses `SyncMcpToolCallbackProvider` in this file.
- **Spring AI `ToolCallback`, `ToolDefinition`, and `ToolMetadata`.** One tool the model may call. The factory wraps callbacks to cap results, count pack-tool calls, and trace MCP calls. MCP callbacks stay uncounted. StdioSpecClient uses `ToolCallback` in this file.

## Training

1. What is `StdioSpecClient` responsible for?
2. Which methods does `StdioSpecClient` expose?
3. What does the test `theServerIsTheJarOnThisJvmsJavaWithASmallHeapRootedAtTheCheckout` cover?

### Answers

1. Starts one spec server for one checkout: the factory-spec-mcp jar, on the java of the JVM the factory runs on, with `SPEC_MCP_ROOT` at that checkout, so the server reads and writes the requirements of that project, in every requirements file it holds and the files they include.
2. `open`.
3. `theServerIsTheJarOnThisJvmsJavaWithASmallHeapRootedAtTheCheckout` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/StdioSpecClientTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/StdioSpecClientTest.java) is the first test of `StdioSpecClient`. It exercises the behavior named by that method: the server is the jar on this jvms java with a small heap rooted at the checkout. Other tests in that file: `theServerIsToldWhetherItMayRunTestsAndForHowLong`, `aCallMayTakeTwoMinutesOrARunAndHalfAMinuteMoreWhenRunsAreOn`, `aRunLimitThatIsNotPositiveIsFourMinutes`, `openingGivesTheStartedClient`, `theToolsAreEveryOneTheServerOffers`, `aFailedHandshakeNamesTheJarAndTheCheckout`, `theReleaseIsTheNameAndVersionTheServerGaveInItsHandshake`.
