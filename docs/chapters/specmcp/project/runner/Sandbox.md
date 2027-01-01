# Sandbox

Package `com.davidparry.factory.specmcp.project.runner`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/runner/Sandbox.java](../../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/runner/Sandbox.java).

## The type

A client's build in a hardened container: `docker run --rm` with no network on a test run, a non-root user, CPU, memory and PID limits, dropped capabilities and no new privileges. Only the checkout is mounted. Dependencies live in `.spec/deps` of that checkout, filled with the network while the build files still match the last fetch, and read offline after that, so a later run cannot write a shared host cache. The fetch uses the verification lifecycle when that command is given, so a later offline `verify` or `check` finds the package plugins. Maven still runs tests and ignores their failures, so Surefire providers land in the cache and a RED fetch still succeeds.

Package-private and protected members:

- `String MAVEN_IMAGE = "maven:3.9.11-eclipse-temurin-25"`
- `String GRADLE_IMAGE = "gradle:9.1.0-jdk25"`
- `String CACHE = ".spec/deps"`
- `String STAMP = CACHE + "/stamp"`
- `static String name()`: A name no other run of this server uses.
- `static String image(Unit unit)`: The image that carries the JDK and the build tool of `unit`.
- `static String user(Path root)`: The host user the container writes the checkout as.
- `static List<String> launch(Path docker, Path root, Path work, String script, String image, boolean network, String name, String user)`: `docker run` of `script` in `work` of the checkout at `root`.
- `static List<String> kill(Path docker, String name)`: Stops the named container.
- `static String fetch(Unit unit, List<String> shown, String stamp)`: The fetch: create the cache, resolve the build with the network, then record `stamp`.
- `static String offline(Unit unit, List<String> shown)`: The offline test or verification command.
- `static boolean cached(Path root, String stamp)`: Whether the cache stamp still matches the build files of `root`.
- `static String stamp(Path root)`: A hash of the build files that decide which dependencies a run needs.

## Training

1. What is `Sandbox` responsible for?
2. Which package-private or protected methods does `Sandbox` declare?
3. What does the test `aMavenRunIsAHardenedOfflineContainerAndTheFetchMayUseTheNetwork` cover?

### Answers

1. A client's build in a hardened container: `docker run --rm` with no network on a test run, a non-root user, CPU, memory and PID limits, dropped capabilities and no new privileges.
2. `name`, `image`, `user`, `launch`, `kill`, `fetch`, `offline`, `cached`, `stamp`.
3. `aMavenRunIsAHardenedOfflineContainerAndTheFetchMayUseTheNetwork` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/runner/SandboxTest.java](../../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/runner/SandboxTest.java) is the first test of `Sandbox`. It exercises the behavior named by that method: a maven run is a hardened offline container and the fetch may use the network. Other tests in that file: `aNestedGradleUnitUsesTheGradleImageAndTheModuleDirectory`, `aMavenModuleFetchKeepsTheReactorSelection`, `theCacheStampFollowsTheBuildFilesAndAMissingStampIsAMiss`.
