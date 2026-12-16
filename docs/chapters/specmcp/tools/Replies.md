# Replies

Package `com.davidparry.factory.specmcp.tools`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/Replies.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/Replies.java).

## The type

Tool replies: a report as indented JSON, or a refusal as plain text marked as an error. Advice is worded for whoever holds the tools: the catalog's rules name the `spec` commands of the tool they came from, and over MCP the same advice names the tools instead.

Package-private and protected members:

- `static CallToolResult json(Object tree)`: `tree`, a JSON value, as the reply.
- `static CallToolResult error(String message)`: `message` as a refusal.
- `static String worded(String text)`: `text` with each command it names replaced by the tool that does the same.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. Replies uses `CallToolResult` in this file.

## Training

1. What is `Replies` responsible for?
2. Which package-private or protected methods does `Replies` declare?
3. Which project types use `Replies`?

### Answers

1. Tool replies: a report as indented JSON, or a refusal as plain text marked as an error.
2. `json`, `error`, `worded`.
3. [SpecTools](SpecTools.md) and [SpecWrites](SpecWrites.md).
