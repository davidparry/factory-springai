# GradleEdit

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/GradleEdit.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/GradleEdit.java).

## The type

Dependencies, platforms and the JUnit Platform added to a Gradle build script by inserting text, in the script's own DSL: a dependency goes in as the last line of the top-level `dependencies` block, which is created when the script has none, and the test task is told to use the JUnit Platform unless the script already says so. Strings and comments are skipped when the blocks are found, and nothing already in the script moves or changes.

Package-private and protected members:

- `String text()`: The script as edited so far.
- `void dependency(String configuration, String coordinate)`: Add `coordinate`, its version left to a platform, to `configuration`.
- `void platform(String coordinate, String version)`: Add the platform `coordinate` at `version` to the test classpath.
- `boolean junitPlatform()`: Tell the test task to use the JUnit Platform; false when the script already does.

## Training

1. What is `GradleEdit` responsible for?
2. Which package-private or protected methods does `GradleEdit` declare?
3. What does the test `aKotlinScriptGetsItsEntriesLastInTheTopLevelBlockPastBracesInCommentsAndStrings` cover?

### Answers

1. Dependencies, platforms and the JUnit Platform added to a Gradle build script by inserting text, in the script's own DSL: a dependency goes in as the last line of the top-level `dependencies` block, which is created when the script has none, and the test task is told to use the JUnit Platform unless the script already says so.
2. `text`, `dependency`, `platform`, `junitPlatform`.
3. `aKotlinScriptGetsItsEntriesLastInTheTopLevelBlockPastBracesInCommentsAndStrings` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/GradleEditTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/GradleEditTest.java) is the first test of `GradleEdit`. It exercises the behavior named by that method: a kotlin script gets its entries last in the top level block past braces in comments and strings. Other tests in that file: `aGroovyScriptWithoutATopLevelBlockGetsOneAtTheEnd`, `anEmptyScriptStartsWithTheBlockAndTheBlockAtTheStartIsFound`, `aBlockClosedAfterContentOnItsLineGetsTheEntryOnALineOfItsOwn`, `anIndentedBlockGetsItsEntriesOneLevelDeeperThanItsOpeningLine`, `aScriptEndingInACommentOrAnOpenStringHasNoBlockToFind`.
