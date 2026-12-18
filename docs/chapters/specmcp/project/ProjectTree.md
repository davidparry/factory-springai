# ProjectTree

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/ProjectTree.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/ProjectTree.java).

## The type

The files of one project as the inspector reads them: directories to a fixed depth, the files in one directory, a file's text, and the source files under a directory. Build output, dependencies and hidden directories are never walked and a symbolic link is never followed, so a listing stays inside the project; every path is relative to the root, `.` being the root itself. Reading stops at the `Limits`, so a large repository inspects about as fast as a small one.

Package-private and protected members:

- `Path root()`
- `static String join(String dir, String name)`: `name` in `dir`, both relative to the root; `.` names `dir` itself.
- `static boolean matches(String glob, String name)`: Whether the file name `name` matches `glob`, where `*` matches any run of characters.
- `List<String> directories()`: Every directory down to the depth limit, the root first, then breadth first in name order.
- `List<String> files(String dir)`: The names of the regular files directly in `dir`, in name order.
- `boolean isFile(String path)`: Whether `path` is a regular file inside the root.
- `boolean isDirectory(String path)`: Whether `path` is a directory inside the root.
- `Optional<String> read(String path)`: The text of `path`; empty when it is not a readable file inside the root, or is over the size limit.
- `List<String> sources(String dir, Collection<String> extensions)`: The files under `dir` whose names end with one of `extensions`, in path order, up to the source limit.

## Training

1. What is `ProjectTree` responsible for?
2. Which package-private or protected methods does `ProjectTree` declare?
3. What does the test `pathsJoinRelativeToTheRoot` cover?

### Answers

1. The files of one project as the inspector reads them: directories to a fixed depth, the files in one directory, a file's text, and the source files under a directory.
2. `root`, `join`, `matches`, `directories`, `files`, `isFile`, `isDirectory`, `read`, `sources`.
3. `pathsJoinRelativeToTheRoot` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/ProjectTreeTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/ProjectTreeTest.java) is the first test of `ProjectTree`. It exercises the behavior named by that method: paths join relative to the root. Other tests in that file: `directoriesAreWalkedBreadthFirstOutsideBuildOutputHiddenDirectoriesAndLinks`, `theWalkStopsAtTheDepthAndCountLimits`, `filesAreTheRegularFilesOfOneDirectory`, `aFileIsReadOnlyWhenItIsInsideSmallEnoughAndText`, `sourcesAreFoundByExtensionUpToTheLimitWithoutFollowingLinks`, `aDirectoryThatCannotBeListedHoldsNothing`.
