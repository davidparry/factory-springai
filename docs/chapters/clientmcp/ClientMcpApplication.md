# ClientMcpApplication

Package `com.davidparry.factory.clientmcp`. Source: [factory-client-mcp/src/main/java/com/davidparry/factory/clientmcp/ClientMcpApplication.java](../../../factory-client-mcp/src/main/java/com/davidparry/factory/clientmcp/ClientMcpApplication.java).

## The type

Starts the local client MCP server. Standard output is the MCP channel, so the banner is off and the process serves no HTTP port. The log configuration sends lines to standard error.

Annotations: `@SpringBootApplication`.

Public surface:

- `static void main(String[] args)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. ClientMcpApplication uses `Banner` in this file.

## Training

1. What is `ClientMcpApplication` responsible for?
2. Which methods does `ClientMcpApplication` expose?
3. Trace `main`. There is no unit test named for this type.

### Answers

1. Starts the local client MCP server.
2. `main`.
3. `main` calls `setBannerMode`, `setWebApplicationType`, `run`. Source: [factory-client-mcp/src/main/java/com/davidparry/factory/clientmcp/ClientMcpApplication.java](../../../factory-client-mcp/src/main/java/com/davidparry/factory/clientmcp/ClientMcpApplication.java).
