# factory-client-mcp

Maven module `com.davidparry:factory-client-mcp`, packaged as a jar. Source: [factory-client-mcp/pom.xml](../../../factory-client-mcp/pom.xml).

## The module

Local stdio MCP server that returns the project URLs mapped to a client id's prefix.

A separate process, the same idea as the git server. It is not a backend and it is not packaged into factory-app. Standard output is the MCP channel, so the log goes to standard error.

Parent: [factory-springai](factory-springai.md).

Libraries: `org.springframework.ai:spring-ai-starter-mcp-server` and `org.springframework.boot:spring-boot-starter-test` (test).

Packages:

- [`com.davidparry.factory.clientmcp`](../clientmcp/ClientMcpApplication.md), in The client MCP server: 4 types

Files:

- [`src/main/resources/application.yml`](../../../factory-client-mcp/src/main/resources/application.yml): The local client MCP server. Read by [ClasspathAgentPackLoader](../adapter/agent/ClasspathAgentPackLoader.md), [CloudFoundryProfileTest](../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java), [ConfiguredJudgeTest](../../../factory-app/src/test/java/com/davidparry/factory/config/ConfiguredJudgeTest.java), [ConfiguredSpendLimitsTest](../../../factory-app/src/test/java/com/davidparry/factory/config/ConfiguredSpendLimitsTest.java), [GitHubChangePublisherTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/GitHubChangePublisherTest.java), [GraphImprovementWorkflowTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/GraphImprovementWorkflowTest.java), [ImprovementRunner](../../../factory-app/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementRunner.java), [LocalOllama](../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/LocalOllama.java) and 12 more.
- [`src/main/resources/client-projects.txt`](../../../factory-client-mcp/src/main/resources/client-projects.txt): Read by [ClientMcpConfiguration](../clientmcp/ClientMcpConfiguration.md), [ClientProjectsTest](../../../factory-client-mcp/src/test/java/com/davidparry/factory/clientmcp/ClientProjectsTest.java) and [application.yml](../../../factory-client-mcp/src/main/resources/application.yml).
- [`src/main/resources/logback-spring.xml`](../../../factory-client-mcp/src/main/resources/logback-spring.xml): The client MCP server's log.

Test sources: 1 files under `src/test/java` and 0 under `src/integration/java`.

Plugins:

- `spring-boot-maven-plugin`: An executable jar the factory's client-mcp profile can launch with java -jar.
- `jacoco-maven-plugin`

## Training

1. What does the `factory-client-mcp` module hold?
2. Which project modules does `factory-client-mcp` use?
3. Which plugins does `factory-client-mcp` configure?

### Answers

1. Local stdio MCP server that returns the project URLs mapped to a client id's prefix.
2. None. It uses libraries only.
3. `spring-boot-maven-plugin`, `jacoco-maven-plugin`.
