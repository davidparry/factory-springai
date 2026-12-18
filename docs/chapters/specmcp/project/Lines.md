# Lines

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Lines.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Lines.java).

## The type

Where each line of a text starts, so an offset is turned into a line number and a line number into its text.

Package-private and protected members:

- `static Lines of(String text)`
- `int at(int offset)`: The line, counting from 1, that `offset` is on.
- `String text(int line)`: The text of line `line`, without its line break.

## Training

1. What is `Lines` responsible for?
2. Which package-private or protected methods does `Lines` declare?
3. Which project types use `Lines`?

### Answers

1. Where each line of a text starts, so an offset is turned into a line number and a line number into its text.
2. `of`, `at`, `text`.
3. [JavaOutline](JavaOutline.md) and [SourceOutline](SourceOutline.md).
