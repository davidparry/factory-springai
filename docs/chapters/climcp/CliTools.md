# CliTools

Package `com.davidparry.factory.climcp`. Source: [factory-cli-mcp/src/main/java/com/davidparry/factory/climcp/CliTools.java](../../../factory-cli-mcp/src/main/java/com/davidparry/factory/climcp/CliTools.java).

## The type

The command tool. The program runs in the session directory this process was started with. The caller does not name that directory, and a path outside it is refused.

Annotations: `@Component`.

Public surface:

- `CliTools(SessionCli cli)`
- `String runCommand(String command, List<String> arguments)`: Runs `command` with `arguments` inside the session directory.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `McpTool`.** Marks a method as a tool on an MCP server. The local Git server uses it for checkout, status, writing a file, and commit. CliTools uses `McpTool` in this file.
- **Spring AI `McpToolParam`.** Describes one argument of an MCP tool. The Git server's tools require the repository URL the caller passes. CliTools uses `McpToolParam` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. CliTools uses `Component` in this file.

## Training

1. What is `CliTools` responsible for?
2. Which methods does `CliTools` expose?
3. Which tests use `CliTools`?

### Answers

1. The command tool.
2. `runCommand`.
3. [SessionCliTest](../../../factory-cli-mcp/src/test/java/com/davidparry/factory/climcp/SessionCliTest.java).
