# RunSettings

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/RunSettings.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/RunSettings.java).

## The type

Whether this server may run a project's tests, how long one run may take, where the build runs, and the environment a run gets. The environment holds only the variables a build tool needs to find itself, a JDK and its caches, taken from the server's own environment, so a token or password the server was started with never reaches a build the client's repository controls. Builds run in a container unless `SPEC_MCP_RUN_SANDBOX` is `host`.

Public surface:

- `RunSettings(boolean enabled, Duration timeout, Map<String, String> environment, String sandbox)`
- `String ENABLED = "SPEC_MCP_RUN_ENABLED"`: Runs are off unless `SPEC_MCP_RUN_ENABLED` is `true`.
- `String TIMEOUT = "SPEC_MCP_RUN_TIMEOUT"`: The longest one run may take, in seconds.
- `String SANDBOX = "SPEC_MCP_RUN_SANDBOX"`: `docker` (the default) or `host`.
- `String DOCKER = "docker"`: A hardened `docker run` of the checkout.
- `String HOST = "host"`: The build on this host, as the factory's user.
- `List<String> PASSED`: The variables a run gets, when the server has them.
- `RunSettings OFF = new RunSettings(false, Duration.ofSeconds(240), Map.of())`: No runs, which is what a server built without settings gets.
- `RunSettings(boolean enabled, Duration timeout, Map<String, String> environment)`: Host execution, for tests that start a real build on this machine.
- `boolean docker()`: Whether a run is a container rather than a process of this host.
- `static RunSettings from(Map<String, String> env)`: The settings `env`, a process environment, asks for.

## Training

1. What is `RunSettings` responsible for?
2. Which methods does `RunSettings` expose?
3. What does the test `runsAreOnOnlyWhenAskedForAndGetOnlyTheBuildToolsVariables` cover?

### Answers

1. Whether this server may run a project's tests, how long one run may take, where the build runs, and the environment a run gets.
2. `docker`, `from`.
3. `runsAreOnOnlyWhenAskedForAndGetOnlyTheBuildToolsVariables` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/RunSettingsTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/RunSettingsTest.java) is the first test of `RunSettings`. It exercises the behavior named by that method: runs are on only when asked for and get only the build tools variables. Other tests in that file: `aToolIsAnExecutableFileOnThePathOrInTheJdk`.
