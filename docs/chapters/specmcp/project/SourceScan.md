# SourceScan

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/SourceScan.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/SourceScan.java).

## The type

One pass over a unit's sources, each file read once: the languages they are written in, the types and packages they declare, the first source each searched-for text appears in, and the first value each capture pattern finds. A type is its package and file name where the language declares packages, else the file's path.

Package-private and protected members:

- `int TYPES = 40`
- `SourceScan scan(List<String> files, boolean production)`: Read every file in `files`, the production sources when `production`.
- `SourceScan captureFile(String file)`: Read one more file that is not a source, such as a properties file, for its captures alone.
- `List<String> languages()`: The languages found, the most used first.
- `Optional<Hit> hit(String literal)`: Where `literal` was first found.
- `Optional<String> captured(String pattern)`: The first group `pattern` first matched.
- `List<String> productionTypes()`: The first production types, in path order.
- `List<String> testTypes()`: The first test types, in path order.
- `int productionFiles()`: How many production sources were read.
- `int testFiles()`: How many test sources were read.
- `Optional<String> commonPackage()`: The longest package every production source sits in, or empty when they share none.

## Training

1. What is `SourceScan` responsible for?
2. Which package-private or protected methods does `SourceScan` declare?
3. What does the test `oneReadOfEachSourceFindsLanguagesTypesTextAndCaptures` cover?

### Answers

1. One pass over a unit's sources, each file read once: the languages they are written in, the types and packages they declare, the first source each searched-for text appears in, and the first value each capture pattern finds.
2. `scan`, `captureFile`, `languages`, `hit`, `captured`, `productionTypes`, `testTypes`, `productionFiles`, `testFiles`, `commonPackage`.
3. `oneReadOfEachSourceFindsLanguagesTypesTextAndCaptures` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/SourceScanTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/SourceScanTest.java) is the first test of `SourceScan`. It exercises the behavior named by that method: one read of each source finds languages types text and captures. Other tests in that file: `sourcesWithoutPackagesAreNamedByPathAndShareNoPackage`, `theCommonPackageIsTheLongestEveryProductionSourceSitsIn`, `onlyTheFirstTypesAreListedButEverySourceIsCounted`.
