# StdioCliClient

Package `com.davidparry.factory.adapter.cli`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/cli/StdioCliClient.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/cli/StdioCliClient.java).

## The type

Starts one command server for one session directory. `CLI_MCP_ROOT` is that directory. The process is not shared with another session.

Public surface:

- `StdioCliClient(String command, String jar)`
- `SessionCommand open(Path directory)`: Starts the server rooted at `directory` and returns the command that talks to it.
- `static McpSyncClient ready(McpSyncClient client)`
- `static McpSyncClient connect(ServerParameters parameters, Duration timeout)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. `StdioCliClient.ready` uses `McpSyncClient`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. StdioCliClient uses `JsonMapper` in this file.

## Training

1. What is `StdioCliClient` responsible for?
2. Which methods does `StdioCliClient` expose?
3. What does the test `theServerIsRootedAtTheSessionDirectory` cover?

### Answers

1. Starts one command server for one session directory.
2. `open`, `ready`, `connect`.
3. `theServerIsRootedAtTheSessionDirectory` in [factory-core/src/test/java/com/davidparry/factory/adapter/cli/StdioCliClientTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/cli/StdioCliClientTest.java) is the first test of `StdioCliClient`. It exercises the behavior named by that method: the server is rooted at the session directory. Other tests in that file: `openingBindsAServerThatStarted`, `openingUsesTheTransportAndAFailedHandshakeIsReported`, `aClientThatStartsIsBoundAndAClientThatDoesNotStartIsClosed`, `buildingTheTransportDoesNotRequireARunningServer`.
