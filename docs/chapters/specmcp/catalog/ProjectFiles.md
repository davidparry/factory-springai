# ProjectFiles

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/ProjectFiles.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/ProjectFiles.java).

## The type

Any file of one project a tool reads or writes: a catalog file, a build file, a test source, the phase log. Every path is relative to the project root and held inside it, and a write lands whole or not at all, by a scratch file renamed over the target, so a reader never sees half a file.

Public surface:

- `ProjectFiles(Path root)`: The files of the project at `root`, a real path.
- `boolean exists(String path)`: Whether `path` is a regular file inside the root.
- `Optional<String> read(String path)`: The text of `path`, empty when there is no such file inside the root.
- `void write(String path, String content)`: Write `content` to `path`, whole or not at all.

## Training

1. What is `ProjectFiles` responsible for?
2. Which methods does `ProjectFiles` expose?
3. What does the test `onlyARegularFileInsideTheRootExists` cover?

### Answers

1. Any file of one project a tool reads or writes: a catalog file, a build file, a test source, the phase log.
2. `exists`, `read`, `write`.
3. `onlyARegularFileInsideTheRootExists` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/ProjectFilesTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/ProjectFilesTest.java) is the first test of `ProjectFiles`. It exercises the behavior named by that method: only a regular file inside the root exists. Other tests in that file: `aFileReadsWholeAndAnythingElseReadsAsNothing`, `aFileThatIsNotTextIsRefused`.
