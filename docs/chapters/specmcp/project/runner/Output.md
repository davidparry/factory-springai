# Output

Package `com.davidparry.factory.specmcp.project.runner`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/runner/Output.java](../../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/runner/Output.java).

## The type

A run's output, read on a thread of its own as it is written so the child never blocks on a full pipe: the last `LIMIT` characters, kept for a run that broke, and whether a line said the build did not compile.

Package-private and protected members:

- `int LIMIT = 8000`
- `static Output read(InputStream stream, List<String> compileFailures)`: Start reading `stream`, a line carrying any of `compileFailures` marking the build as broken.
- `void await(Duration wait)`: Wait up to `wait` for the output to end, which it does when the run and every process it started exit.
- `boolean compiled()`: Whether no line so far said the build did not compile.
- `String tail()`: The last `LIMIT` characters read so far.

## Training

1. What is `Output` responsible for?
2. Which package-private or protected methods does `Output` declare?
3. What does the test `theOutputKeepsItsLastCharactersAndNoticesALineSayingTheBuildDidNotCompile` cover?

### Answers

1. A run's output, read on a thread of its own as it is written so the child never blocks on a full pipe: the last `LIMIT` characters, kept for a run that broke, and whether a line said the build did not compile.
2. `read`, `await`, `compiled`, `tail`.
3. `theOutputKeepsItsLastCharactersAndNoticesALineSayingTheBuildDidNotCompile` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/runner/OutputTest.java](../../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/project/runner/OutputTest.java) is the first test of `Output`. It exercises the behavior named by that method: the output keeps its last characters and notices a line saying the build did not compile. Other tests in that file: `anOutputThatCannotBeReadToItsEndSaysSo`, `anInterruptedWaitReturnsAndKeepsTheInterrupt`.
