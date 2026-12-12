# application-client-mcp.yml

Spring Boot configuration in `factory-app`. Source: [factory-app/src/main/resources/application-client-mcp.yml](../../../../factory-app/src/main/resources/application-client-mcp.yml).

## The file

The local client MCP server as a stdio client. The profile is off unless it is named. The readiness judge is given repositories\_for\_client, and the factory calls that tool when it checks a project out. A foundation deploy does not start this process, and the laptop Cloud Foundry script does not add the profile. ops/local/run.sh does.

Settings:

- `spring`
- `spring.ai`

## Training

1. What is `application-client-mcp.yml` for?
2. Which settings does `application-client-mcp.yml` set?
3. Which tests run with the `client-mcp` profile?

### Answers

1. The local client MCP server as a stdio client.
2. `spring.ai`.
3. [ChuckSmokeE2EIT](../suites/ChuckSmokeE2EIT.md) and [CloudFoundryProfileTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java) name it.
