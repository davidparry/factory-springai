# McpClientConfig

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/McpClientConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/McpClientConfig.java).

## The type

The factory's MCP meta converter, and the check that it is the only one the client will use.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `FactoryMcpMetaConverter factoryMcpMetaConverter()`
- `McpMetaStartupCheck mcpMetaStartupCheck(ObjectProvider<ToolContextToMcpMetaConverter> converters)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ToolContextToMcpMetaConverter`.** Copies selected tool-context values into an MCP call's params._meta. This factory's converter is the only one, and it copies the agent id and the call's id alone. McpClientConfig uses `ToolContextToMcpMetaConverter` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. McpClientConfig uses `ObjectProvider` in this file.

## Training

1. What is `McpClientConfig` responsible for?
2. Which beans does `McpClientConfig` define?
3. What does the `mcpMetaStartupCheck` bean of `McpClientConfig` take?

### Answers

1. The factory's MCP meta converter, and the check that it is the only one the client will use.
2. `factoryMcpMetaConverter`, `mcpMetaStartupCheck`.
3. `mcpMetaStartupCheck` takes `converters` (`ObjectProvider<ToolContextToMcpMetaConverter>`), which Spring injects. Source: [factory-core/src/main/java/com/davidparry/factory/config/McpClientConfig.java](../../../factory-core/src/main/java/com/davidparry/factory/config/McpClientConfig.java).
