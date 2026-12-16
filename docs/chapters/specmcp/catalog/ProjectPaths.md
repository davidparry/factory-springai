# ProjectPaths

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/ProjectPaths.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/ProjectPaths.java).

## The type

Paths a caller names, held inside the project root. A path reaches the server from a model's tool call as often as from a person, so an absolute path, a `..` that climbs out, and a symbolic link that points out are all refused the same way: as if the file were not there.

Public surface:

- `static Optional<Path> confine(Path root, String relative)`: `relative` under `root`, a real path, when it stays there: by its text, and once every symbolic link along the part that exists is followed.
- `static String reason(IOException ex)`: Why an IO operation failed, in the words the catalog's errors have always used.

## Training

1. What is `ProjectPaths` responsible for?
2. Which methods does `ProjectPaths` expose?
3. What does the test `aPathThatStaysUnderTheRootIsHeldThereEvenBeforeItExists` cover?

### Answers

1. Paths a caller names, held inside the project root.
2. `confine`, `reason`.
3. `aPathThatStaysUnderTheRootIsHeldThereEvenBeforeItExists` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/ProjectPathsTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/ProjectPathsTest.java) is the first test of `ProjectPaths`. It exercises the behavior named by that method: a path that stays under the root is held there even before it exists. Other tests in that file: `aPathThatClimbsOutIsRefused`, `aSymbolicLinkThatPointsOutIsRefused`, `aDanglingSymbolicLinkIsRefused`, `aFailureIsGivenInTheWordsTheCatalogHasAlwaysUsed`.
