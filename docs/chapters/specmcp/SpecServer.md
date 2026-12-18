# SpecServer

Package `com.davidparry.factory.specmcp`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/SpecServer.java](../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/SpecServer.java).

## The type

The spec MCP server: the `SpecTools` of one project root behind an MCP transport. It names itself with the version it was built as, which the factory records with every catalog write so a spec change can be traced to the server that made it.

Public surface:

- `String NAME = "factory-spec-mcp"`: The name the server gives in its handshake.
- `static McpSyncServer start(Path root, McpServerTransportProvider transport)`: Serve the spec tools of `root`, a real path, over `transport`, with test runs off.
- `static McpSyncServer start(Path root, McpServerTransportProvider transport, RunSettings settings)`: Serve the spec tools of `root`, a real path, over `transport`, running tests as `settings` allow.
- `static String version()`: The version this server was built as.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. `SpecServer.start` uses `McpSyncServer`.

## Training

1. What is `SpecServer` responsible for?
2. Which methods does `SpecServer` expose?
3. What does the test `theHandshakeNamesTheServerItsBuildAndHowToUseTheTools` cover?

### Answers

1. The spec MCP server: the `SpecTools` of one project root behind an MCP transport.
2. `start`, `version`.
3. `theHandshakeNamesTheServerItsBuildAndHowToUseTheTools` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/SpecServerTest.java](../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/SpecServerTest.java) is the first test of `SpecServer`. It exercises the behavior named by that method: the handshake names the server its build and how to use the tools. Other tests in that file: `theToolsListedAreTheOnesServedEachWithItsSchema`, `aCallThatBreaksItsSchemaIsRefusedBeforeItRunsAndAnUnknownToolIsAProtocolError`.
