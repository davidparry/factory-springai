# McpMetaStartupCheck

Package `com.davidparry.factory.config`. Source: [factory-core/src/main/java/com/davidparry/factory/config/McpMetaStartupCheck.java](../../../factory-core/src/main/java/com/davidparry/factory/config/McpMetaStartupCheck.java).

## The type

Fails startup when the MCP client is on the classpath and the registered converter is not `FactoryMcpMetaConverter`. A stock callback would otherwise send an empty `_meta`, or every tool-context entry, including the work id.

Public surface:

- `void afterSingletonsInstantiated()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `ToolContextToMcpMetaConverter`.** Copies selected tool-context values into an MCP call's params._meta. This factory's converter is the only one, and it copies the agent id and the call's id alone. McpMetaStartupCheck uses `ToolContextToMcpMetaConverter` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. McpMetaStartupCheck implements `SmartInitializingSingleton`.

## Training

1. What is `McpMetaStartupCheck` responsible for?
2. Which methods does `McpMetaStartupCheck` expose?
3. What does the test `theFactoryConverterIsAccepted` cover?

### Answers

1. Fails startup when the MCP client is on the classpath and the registered converter is not `FactoryMcpMetaConverter`.
2. `afterSingletonsInstantiated`.
3. `theFactoryConverterIsAccepted` in [factory-core/src/test/java/com/davidparry/factory/config/McpMetaStartupCheckTest.java](../../../factory-core/src/test/java/com/davidparry/factory/config/McpMetaStartupCheckTest.java) is the first test of `McpMetaStartupCheck`. It exercises the behavior named by that method: the factory converter is accepted. Other tests in that file: `aMissingConverterFailsStartup`, `theStockConverterFailsStartup`.
