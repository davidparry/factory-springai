# SpecMcpApplication

Package `com.davidparry.factory.specmcp`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/SpecMcpApplication.java](../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/SpecMcpApplication.java).

## The type

Starts the spec MCP server on standard input and output for the project named by `SPEC_MCP_ROOT`. `SPEC_MCP_RUN_ENABLED`, `SPEC_MCP_RUN_TIMEOUT` and `SPEC_MCP_RUN_SANDBOX` say whether, for how long, and whether in a container or on this host it may run the project's tests. Standard output carries the protocol alone; logging goes to standard error. The server stops when its client closes standard input.

Public surface:

- `static void main(String[] args)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. SpecMcpApplication uses `Logger` in this file.
- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. SpecMcpApplication uses `JacksonMcpJsonMapper` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. SpecMcpApplication uses `JsonMapper` in this file.

## Training

1. What is `SpecMcpApplication` responsible for?
2. Which methods does `SpecMcpApplication` expose?
3. Trace `main`. There is no unit test named for this type.

### Answers

1. Starts the spec MCP server on standard input and output for the project named by `SPEC_MCP_ROOT`.
2. `main`.
3. `main` calls `getenv`, `isBlank`, `error`, `exit`, `of`, `toRealPath`, `from`, `start`, `builder`, `build`, `info`, `version`, `enabled`, `sandbox`, `timeout`, `toSeconds`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/SpecMcpApplication.java](../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/SpecMcpApplication.java).
