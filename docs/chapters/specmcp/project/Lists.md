# Lists

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Lists.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Lists.java).

## The type

A list or map the data definitions left out read as empty, so no caller checks for null.

Package-private and protected members:

- `static <T> List<T> of(List<T> value)`
- `static <K, V> Map<K, V> of(Map<K, V> value)`

## Training

1. What is `Lists` responsible for?
2. Which package-private or protected methods does `Lists` declare?
3. Which project types use `Lists`?

### Answers

1. A list or map the data definitions left out read as empty, so no caller checks for null.
2. `of`.
3. [Architecture](Architecture.md), [Recipe](Recipe.md) and [Signatures](Signatures.md).
