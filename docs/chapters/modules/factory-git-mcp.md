# factory-git-mcp

Maven module `com.davidparry:factory-git-mcp`, packaged as a jar. Source: [factory-git-mcp/pom.xml](../../../factory-git-mcp/pom.xml).

## The module

Local stdio MCP server that checks out a public HTTPS repository the caller names and commits only when this machine can already log in over SSH.

A separate process, the same idea as the spec harness. It is not a backend and it is not packaged into factory-app. Standard output is the MCP channel, so the log goes to standard error.

Parent: [factory-springai](factory-springai.md).

Libraries: `org.springframework.ai:spring-ai-starter-mcp-server` and `org.springframework.boot:spring-boot-starter-test` (test).

Packages:

- [`com.davidparry.factory.gitmcp`](../gitmcp/GitHubPages.md), in The Git MCP server: 6 types

Files:

- [`src/main/resources/application.yml`](../../../factory-git-mcp/src/main/resources/application.yml): The local Git MCP server. Read by [ClasspathAgentPackLoader](../adapter/agent/ClasspathAgentPackLoader.md), [CloudFoundryProfileTest](../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java), [ConfiguredJudgeTest](../../../factory-app/src/test/java/com/davidparry/factory/config/ConfiguredJudgeTest.java), [ConfiguredSpendLimitsTest](../../../factory-app/src/test/java/com/davidparry/factory/config/ConfiguredSpendLimitsTest.java), [GitHubChangePublisherTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/improvement/GitHubChangePublisherTest.java), [GraphImprovementWorkflowTest](../../../factory-core/src/test/java/com/davidparry/factory/adapter/graph/GraphImprovementWorkflowTest.java), [ImprovementRunner](../../../factory-app/src/test/java/com/davidparry/factory/adapter/improvement/ImprovementRunner.java), [LocalOllama](../../../factory-app/src/integration/java/com/davidparry/factory/testsupport/LocalOllama.java) and 12 more.
- [`src/main/resources/logback-spring.xml`](../../../factory-git-mcp/src/main/resources/logback-spring.xml): The Git MCP server's log.

Test sources: 4 files under `src/test/java` and 1 under `src/integration/java`.

Plugins:

- `spring-boot-maven-plugin`: An executable jar the factory's git-mcp profile can launch with java -jar.
- `jacoco-maven-plugin`

## Training

1. What does the `factory-git-mcp` module hold?
2. Which project modules does `factory-git-mcp` use?
3. Which plugins does `factory-git-mcp` configure?

### Answers

1. Local stdio MCP server that checks out a public HTTPS repository the caller names and commits only when this machine can already log in over SSH.
2. None. It uses libraries only.
3. `spring-boot-maven-plugin`, `jacoco-maven-plugin`.
