# CliMcpConfiguration

Package `com.davidparry.factory.climcp`. Source: [factory-cli-mcp/src/main/java/com/davidparry/factory/climcp/CliMcpConfiguration.java](../../../factory-cli-mcp/src/main/java/com/davidparry/factory/climcp/CliMcpConfiguration.java).

## The type

The session directory this process may run commands in. `CLI_MCP_ROOT` is that directory, chosen by the factory when it starts this process for one server session. A process without it does not start, so a command cannot fall back to some other folder.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `SessionCli sessionCli()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. CliMcpConfiguration uses `Bean` in this file.

## Training

1. What is `CliMcpConfiguration` responsible for?
2. Which beans does `CliMcpConfiguration` define?
3. What does the test `theSessionDirectoryComesFromTheEnvironmentAndABlankValueIsRefused` cover?

### Answers

1. The session directory this process may run commands in.
2. `sessionCli`.
3. `theSessionDirectoryComesFromTheEnvironmentAndABlankValueIsRefused` in [factory-cli-mcp/src/test/java/com/davidparry/factory/climcp/CliMcpConfigurationTest.java](../../../factory-cli-mcp/src/test/java/com/davidparry/factory/climcp/CliMcpConfigurationTest.java) is the first test of `CliMcpConfiguration`. It exercises the behavior named by that method: the session directory comes from the environment and a blank value is refused.
