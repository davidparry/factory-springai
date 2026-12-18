# MavenEdit

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/MavenEdit.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/MavenEdit.java).

## The type

Dependencies and BOM imports added to a `pom.xml` by inserting text: each new entry goes in as the last child of its container, the container is created when the POM has none, and indentation and line endings follow the file. Nothing already in the file moves or changes.

Package-private and protected members:

- `String text()`: The POM as edited so far.
- `void dependency(String coordinate, String version, String scope)`: Add the dependency `coordinate` with `scope`, versioned by `version` when it is not managed.
- `void bom(String coordinate, String version)`: Import the BOM `coordinate` at `version` into the dependency management.

## Training

1. What is `MavenEdit` responsible for?
2. Which package-private or protected methods does `MavenEdit` declare?
3. What does the test `aDependencyGoesLastInItsListAndABomInADependencyManagementCreatedForIt` cover?

### Answers

1. Dependencies and BOM imports added to a `pom.xml` by inserting text: each new entry goes in as the last child of its container, the container is created when the POM has none, and indentation and line endings follow the file.
2. `text`, `dependency`, `bom`.
3. `aDependencyGoesLastInItsListAndABomInADependencyManagementCreatedForIt` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/MavenEditTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/MavenEditTest.java) is the first test of `MavenEdit`. It exercises the behavior named by that method: a dependency goes last in its list and a bom in a dependency management created for it. Other tests in that file: `aSelfClosingListIsOpenedAndTabsAndCarriageReturnsAreKept`, `aListClosedOnALineOfItsOwnContentGetsTheEntryAfterThatContent`, `anEmptyProjectGetsTheDefaultIndentation`.
