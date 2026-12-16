# CatalogFiles

Package `com.davidparry.factory.specmcp.catalog`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/CatalogFiles.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/catalog/CatalogFiles.java).

## The type

The requirements catalog of one project on disk: `requirements/requirements.json` and every file it includes, read fresh on each call so the spec someone just saved is the spec that is read. A write lands whole or not at all, by a scratch file renamed over the target, so a reader never sees half a file.

Public surface:

- `String SPEC_DIR = "requirements"`: The directory of the root document, relative to the project root.
- `CatalogFiles(Path root)`: The catalog of the project at `root`, a real path.
- `static String projectPath(String catalogPath)`: A catalog path as the project sees it: `payments.json` is `requirements/payments.json`.
- `static String catalogRelative(String file)`: A spec file named either way, as a catalog path: without a leading `requirements/`.
- `SpecCatalog load()`: The whole include tree, depth-first in listed order from the root document.
- `String readRaw(String catalogPath)`: The text of the catalog file at `catalogPath`.
- `boolean readable(String catalogPath)`: Whether the catalog file at `catalogPath` can be read.
- `void write(String path, String content)`: Write `content` to `path`, relative to the project root, whole or not at all.

## Training

1. What is `CatalogFiles` responsible for?
2. Which methods does `CatalogFiles` expose?
3. What does the test `theIncludeTreeLoadsDepthFirstInListedOrder` cover?

### Answers

1. The requirements catalog of one project on disk: `requirements/requirements.json` and every file it includes, read fresh on each call so the spec someone just saved is the spec that is read.
2. `projectPath`, `catalogRelative`, `load`, `readRaw`, `readable`, `write`.
3. `theIncludeTreeLoadsDepthFirstInListedOrder` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/CatalogFilesTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/catalog/CatalogFilesTest.java) is the first test of `CatalogFiles`. It exercises the behavior named by that method: the include tree loads depth first in listed order. Other tests in that file: `aFileIncludedTwiceIsRefused`, `anIncludeThatEscapesTheSpecDirectoryIsRefused`, `aMissingOrUnreadableFileIsRefusedWithWhy`, `aSpecFileIsNamedEitherWay`, `aWriteLandsWholeAndLeavesNoScratchFileBehind`, `aWriteOutsideTheProjectIsRefused`, `aWriteWhoseDirectoryCannotBeMadeIsRefused`, `aWriteIntoADirectoryThatRefusesItIsRefused`, `aWriteThatCannotReplaceItsTargetRemovesTheScratchFile`.
