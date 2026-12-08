# ClientTools

Package `com.davidparry.factory.clientmcp`. Source: [factory-client-mcp/src/main/java/com/davidparry/factory/clientmcp/ClientTools.java](../../../factory-client-mcp/src/main/java/com/davidparry/factory/clientmcp/ClientTools.java).

## The type

The client MCP tool. It answers with the project URLs mapped to the letters before the colon in the client id. It does not check a repository out.

Annotations: `@Component`.

Public surface:

- `ClientTools(ClientProjects projects)`
- `String repositoriesForClient(String clientId)`: The project URLs for `clientId`, one per line.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `McpTool`.** Marks a method as a tool on an MCP server. The local Git server uses it for checkout, status, writing a file, and commit. ClientTools uses `McpTool` in this file.
- **Spring AI `McpToolParam`.** Describes one argument of an MCP tool. The Git server's tools require the repository URL the caller passes. ClientTools uses `McpToolParam` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ClientTools uses `Component` in this file.

## Training

1. What is `ClientTools` responsible for?
2. Which methods does `ClientTools` expose?
3. Which tests use `ClientTools`?

### Answers

1. The client MCP tool.
2. `repositoriesForClient`.
3. [ClientProjectsTest](../../../factory-client-mcp/src/test/java/com/davidparry/factory/clientmcp/ClientProjectsTest.java).
