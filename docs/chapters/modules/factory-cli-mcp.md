# factory-cli-mcp

Maven module `com.davidparry:factory-cli-mcp`, packaged as a jar. Source: [factory-cli-mcp/pom.xml](../../../factory-cli-mcp/pom.xml).

## The module

Local stdio MCP server that runs a command only inside the session directory it was started with.

Parent: [factory-springai](factory-springai.md).

Libraries: `org.springframework.ai:spring-ai-starter-mcp-server`, `org.springframework.boot:spring-boot-starter-test` (test) and `com.tngtech.archunit:archunit-junit5` (test).

Packages:

- [`com.davidparry.factory.climcp`](../climcp/CliMcpApplication.md), in The command MCP server: 4 types

Files:

- [`src/main/resources/application.yml`](../../../factory-cli-mcp/src/main/resources/application.yml): The local command MCP server. Read by [ClasspathAgentPackLoader](../adapter/agent/ClasspathAgentPackLoader.md), [CloudFoundryProfileTest](../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java), [ConfiguredJudgeTest](../../../factory-app/src/test/java/com/davidparry/factory/config/ConfiguredJudgeTest.java), [ConfiguredSpendLimitsTest](../../../factory-app/src/test/java/com/davidparry/factory/config/ConfiguredSpendLimitsTest.java), [GitHubChangePublisherTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/GitHubChangePublisherTest.java), [GraphImprovementWorkflowTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/GraphImprovementWorkflowTest.java), [ImprovementRunner](../../../factory-app/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementRunner.java), [LocalOllama](../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/LocalOllama.java) and 13 more.
- [`src/main/resources/logback-spring.xml`](../../../factory-cli-mcp/src/main/resources/logback-spring.xml): The command MCP server's log.

Test sources: 4 files under `src/test/java` and 0 under `src/integration/java`.

Plugins:

- `spring-boot-maven-plugin`
- `maven-surefire-plugin`
- `jacoco-maven-plugin`

## Training

1. What does the `factory-cli-mcp` module hold?
2. Which project modules does `factory-cli-mcp` use?
3. Which plugins does `factory-cli-mcp` configure?

### Answers

1. Local stdio MCP server that runs a command only inside the session directory it was started with.
2. None. It uses libraries only.
3. `spring-boot-maven-plugin`, `maven-surefire-plugin`, `jacoco-maven-plugin`.
