# application-git-mcp.yml

Spring Boot configuration in `factory-app`. Source: [factory-app/src/main/resources/application-git-mcp.yml](../../../../factory-app/src/main/resources/application-git-mcp.yml).

## The file

The local Git MCP server as a stdio client. The profile is off unless it is named. No factory agent is given this server's tools. A foundation deploy does not start this process, and the laptop Cloud Foundry script does not add the profile. ops/local/run.sh does.

Settings:

- `spring`
- `spring.ai`

## Training

1. What is `application-git-mcp.yml` for?
2. Which settings does `application-git-mcp.yml` set?
3. Which tests run with the `git-mcp` profile?

### Answers

1. The local Git MCP server as a stdio client.
2. `spring.ai`.
3. [ChuckSmokeE2EIT](../suites/ChuckSmokeE2EIT.md) and [CloudFoundryProfileTest](../../../../factory-app/src/test/java/com/davidparry/factory/config/CloudFoundryProfileTest.java) name it.
