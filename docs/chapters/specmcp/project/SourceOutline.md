# SourceOutline

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/SourceOutline.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/SourceOutline.java).

## The type

What `source_outline` reports for one unit: the conventions for its languages and for the frameworks found in it, then an outline of each source file under its production and test roots. A Java file is read by `JavaOutline`; a file in another language gives the lines its language's declaration patterns match. Packages and types narrow the files outlined, and the reply stops at a size limit and says how many files it left out. Nothing here writes a file.

Public surface:

- `SourceOutline(Path root)`: The outlines of the project at `root`, a real path.
- `Map<String, Object> outline(Unit unit, List<String> packages, List<String> types)`: The conventions for `unit` and the outline of each of its source files, only those in one of `packages` or declaring one of `types` when either is given.

## Training

1. What is `SourceOutline` responsible for?
2. Which methods does `SourceOutline` expose?
3. What does the test `theConventionsComeFirstThenEachSourceOfTheUnitWithItsTypesAndMembers` cover?

### Answers

1. What `source_outline` reports for one unit: the conventions for its languages and for the frameworks found in it, then an outline of each source file under its production and test roots.
2. `outline`.
3. `theConventionsComeFirstThenEachSourceOfTheUnitWithItsTypesAndMembers` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/SourceOutlineTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/SourceOutlineTest.java) is the first test of `SourceOutline`. It exercises the behavior named by that method: the conventions come first then each source of the unit with its types and members. Other tests in that file: `packagesAndTypesNarrowTheFilesOutlined`, `aReplyStopsAtItsLimitAndSaysHowManyFilesItLeftOut`, `aSourceInAnotherLanguageGivesTheLinesItsDeclarationPatternsMatch`, `aLanguageWithoutPatternsOrAPatternWhoseNameDidNotMatchDeclaresNothing`.
