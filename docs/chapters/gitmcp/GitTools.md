# GitTools

Package `com.davidparry.factory.gitmcp`. Source: [factory-git-mcp/src/main/java/com/davidparry/factory/gitmcp/GitTools.java](../../../factory-git-mcp/src/main/java/com/davidparry/factory/gitmcp/GitTools.java).

## The type

The Git MCP tools. Each one takes the repository URL the caller passes. Nothing here chooses a repository, and writing a file does not commit it.

Annotations: `@Component`.

Public surface:

- `GitTools(GitWorkspace workspace)`
- `String cloneRepository(String url)`: Checks out `url` when it is a public https repository.
- `String cloneRepository(String url, String session)`: Checks out `url`.
- `String repositoryStatus(String url)`: The branch and porcelain status of the checkout for `url`.
- `String repositoryStatus(String url, String session)`: The branch and porcelain status of the checkout for `url` under `session`.
- `String writeFile(String url, String path, String contents)`: Writes `contents` at `path` inside the checkout.
- `String writeFile(String url, String session, String path, String contents)`: Writes `contents` at `path` inside the checkout under `session`.
- `String commit(String url, String message)`: Commits the checkout when this machine can already log in to the host over SSH.
- `String commit(String url, String session, String message)`: Commits the checkout under `session` when SSH login already succeeds.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring AI `McpTool`.** Marks a method as a tool on an MCP server. The local Git server uses it for checkout, status, writing a file, and commit. GitTools uses `McpTool` in this file.
- **Spring AI `McpToolParam`.** Describes one argument of an MCP tool. The Git server's tools require the repository URL the caller passes. GitTools uses `McpToolParam` in this file.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. GitTools uses `Component` in this file.

## Training

1. What is `GitTools` responsible for?
2. Which methods does `GitTools` expose?
3. Which tests use `GitTools`?

### Answers

1. The Git MCP tools.
2. `cloneRepository`, `repositoryStatus`, `writeFile`, `commit`.
3. [GitWorkspaceTest](../../../factory-git-mcp/src/test/java/com/davidparry/factory/gitmcp/GitWorkspaceTest.java).
