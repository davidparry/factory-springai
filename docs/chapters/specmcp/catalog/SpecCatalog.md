# SpecCatalog

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/SpecCatalog.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/SpecCatalog.java).

## The type

The whole spec tree: the root document first, then every included file depth-first in listed order. Each document keeps its path, so a write goes back to the file a requirement actually lives in.

Public surface:

- `String ROOT = "requirements.json"`: The root document's name.
- `SpecCatalog(List<SpecFile> files)`
- `SpecFile root()`
- `List<SpecFile> files()`
- `Spec merged()`: The catalog as one document: the root's project and description, and every file's requirements in catalog order, a file's own before those of the files it includes.
- `Optional<String> sourceOf(String id)`: The path of the file declaring `id`.
- `Optional<SpecFile> file(String path)`
- `Optional<String> parentOf(String path)`: The file that includes `path`; empty for the root, which nothing includes.
- `SpecCatalog copy()`: A copy that shares nothing with this one, for a mutation to change.
- `static String parentDir(String path)`: The directory part of a catalog path, empty for a file beside the root.
- `static Optional<String> resolveInclude(String dir, String include)`: `include` resolved against the directory of the file declaring it, by its text: `.` stays, `..` goes up.

## Training

1. What is `SpecCatalog` responsible for?
2. Which methods does `SpecCatalog` expose?
3. What does the test `aFileBesideTheRootHasNoDirectory` cover?

### Answers

1. The whole spec tree: the root document first, then every included file depth-first in listed order.
2. `root`, `files`, `merged`, `sourceOf`, `file`, `parentOf`, `copy`, `parentDir`, `resolveInclude`.
3. `aFileBesideTheRootHasNoDirectory` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/SpecCatalogTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/SpecCatalogTest.java) is the first test of `SpecCatalog`. It exercises the behavior named by that method: a file beside the root has no directory. Other tests in that file: `anIncludeResolvesAgainstTheDirectoryOfTheFileDeclaringIt`, `anIncludeThatLeavesOrNamesTheSpecDirectoryResolvesToNothing`.
