# Resources

Package `com.davidparry.factory.specmcp.project`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Resources.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/project/Resources.java).

## The type

The data definitions and templates the server was built with, read off its classpath.

Package-private and protected members:

- `static boolean exists(String path)`: Whether the classpath holds `path`.
- `static <T> T json(String path, Class<T> type)`: The JSON resource at `path` as a `type`.
- `static String text(String path)`: The text of the resource at `path`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. Resources uses `JsonMapper` in this file.

## Training

1. What is `Resources` responsible for?
2. Which package-private or protected methods does `Resources` declare?
3. Which project types use `Resources`?

### Answers

1. The data definitions and templates the server was built with, read off its classpath.
2. `exists`, `json`, `text`.
3. [Architecture](Architecture.md), [Recipe](Recipe.md) and [Signatures](Signatures.md).
