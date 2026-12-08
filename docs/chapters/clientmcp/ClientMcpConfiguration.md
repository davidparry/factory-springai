# ClientMcpConfiguration

Package `com.davidparry.factory.clientmcp`. Source: [factory-client-mcp/src/main/java/com/davidparry/factory/clientmcp/ClientMcpConfiguration.java](../../../factory-client-mcp/src/main/java/com/davidparry/factory/clientmcp/ClientMcpConfiguration.java).

## The type

The project map the client tool reads. The file is `client-projects.txt` on the classpath.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `ClientProjects clientProjects()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ClientMcpConfiguration uses `Bean` in this file.

## Training

1. What is `ClientMcpConfiguration` responsible for?
2. Which beans does `ClientMcpConfiguration` define?
3. Which tests use `ClientMcpConfiguration`?

### Answers

1. The project map the client tool reads.
2. `clientProjects`.
3. [ClientProjectsTest](../../../factory-client-mcp/src/test/java/com/davidparry/factory/clientmcp/ClientProjectsTest.java).
