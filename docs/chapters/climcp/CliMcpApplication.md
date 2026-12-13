# CliMcpApplication

Package `com.davidparry.factory.climcp`. Source: [factory-cli-mcp/src/main/java/com/davidparry/factory/climcp/CliMcpApplication.java](../../../factory-cli-mcp/src/main/java/com/davidparry/factory/climcp/CliMcpApplication.java).

## The type

Starts the local command MCP server. Standard output is the MCP channel, so the banner is off and the process serves no HTTP port. The log configuration sends lines to standard error.

Annotations: `@SpringBootApplication`.

Public surface:

- `static void main(String[] args)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Boot.** Starts the process, serves HTTP and the actuator endpoints, binds application.yml onto @ConfigurationProperties classes, and auto-configures beans under conditions, among them the factory's own @ConditionalOnBackend. The admin API's token filter is a servlet filter. CliMcpApplication uses `Banner` in this file.

## Training

1. What is `CliMcpApplication` responsible for?
2. Which methods does `CliMcpApplication` expose?
3. Trace `main`. There is no unit test named for this type.

### Answers

1. Starts the local command MCP server.
2. `main`.
3. `main` calls `setBannerMode`, `setWebApplicationType`, `run`. Source: [factory-cli-mcp/src/main/java/com/davidparry/factory/climcp/CliMcpApplication.java](../../../factory-cli-mcp/src/main/java/com/davidparry/factory/climcp/CliMcpApplication.java).
