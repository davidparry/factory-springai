# GitMcpConfiguration

Package `com.davidparry.factory.gitmcp`. Source: [factory-git-mcp/src/main/java/com/davidparry/factory/gitmcp/GitMcpConfiguration.java](../../../factory-git-mcp/src/main/java/com/davidparry/factory/gitmcp/GitMcpConfiguration.java).

## The type

The workspace the Git tools share. `GIT_MCP_ROOT` chooses its directory. Otherwise the checkouts live under the user's `.factory/git-mcp` directory.

Annotations: `@Configuration(proxyBeanMethods = false)`.

Beans:

- `GitWorkspace gitWorkspace()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. GitMcpConfiguration uses `Bean` in this file.

## Training

1. What is `GitMcpConfiguration` responsible for?
2. Which beans does `GitMcpConfiguration` define?
3. What does the test `theWorkspaceRootFollowsGitMcpRootOrTheHomeDirectory` cover?

### Answers

1. The workspace the Git tools share.
2. `gitWorkspace`.
3. `theWorkspaceRootFollowsGitMcpRootOrTheHomeDirectory` in [factory-git-mcp/src/test/java/com/davidparry/factory/gitmcp/GitMcpConfigurationTest.java](../../../factory-git-mcp/src/test/java/com/davidparry/factory/gitmcp/GitMcpConfigurationTest.java) is the first test of `GitMcpConfiguration`. It exercises the behavior named by that method: the workspace root follows git mcp root or the home directory.
