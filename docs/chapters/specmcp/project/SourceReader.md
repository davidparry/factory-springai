# SourceReader

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/SourceReader.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/SourceReader.java).

## The type

What `source_read` gives: lines of one file of a unit, a file under its production, test or test-resource roots or its features directory, or its build file. A hidden path, such as `.git` or `.spec`, and every other path are refused, and one read stops at lines and about characters, a longer line cut at that limit, saying where to read on. Nothing here writes a file.

Public surface:

- `SourceReader(Path root)`: The reads of the project at `root`, a real path.
- `Map<String, Object> read(Unit unit, String path, Long from, Long to)`: Lines `from` to `to` of `path`, relative to the project root: from the first line when `from` is null, and lines on when `to` is.

## Training

1. What is `SourceReader` responsible for?
2. Which methods does `SourceReader` expose?
3. What does the test `aSourceIsReadWholeWhenNoLinesAreNamed` cover?

### Answers

1. What `source_read` gives: lines of one file of a unit, a file under its production, test or test-resource roots or its features directory, or its build file.
2. `read`.
3. `aSourceIsReadWholeWhenNoLinesAreNamed` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/SourceReaderTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/SourceReaderTest.java) is the first test of `SourceReader`. It exercises the behavior named by that method: a source is read whole when no lines are named. Other tests in that file: `aLineRangeIsReadAndTheReplySaysWhereToReadOn`, `theBuildFileTestResourcesAndFeaturesAreReadToo`, `aHiddenPathAndEveryPathOutsideTheRootsAreRefused`, `aMissingOrBinaryFileIsNotRead`, `linesOutsideTheFileAreRefused`, `anEmptyFileReadsAsNoLines`, `oneReadStopsAtItsLineAndSizeLimitsAndCutsALineLongerThanTheSizeLimit`.
