# application-spec-mcp.yml

Spring Boot configuration in `factory-app`. Source: [factory-app/src/main/resources/application-spec-mcp.yml](../../../../factory-app/src/main/resources/application-spec-mcp.yml).

## The file

The spec harness as a stdio MCP server. ops/cloudfoundry/local/run.sh adds this profile when it finds the spec binary. The requirements chat uses the tools that write and validate requirements/requirements.json. A foundation deploy does not start this process.

Settings:

- `spring`
- `spring.ai`

## Training

1. What is `application-spec-mcp.yml` for?
2. Which settings does `application-spec-mcp.yml` set?
3. Which tests run with the `spec-mcp` profile?

### Answers

1. The spec harness as a stdio MCP server.
2. `spring.ai`.
3. [CloudFoundryProfileTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java) name it.
