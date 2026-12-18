# SpecTools

Package `com.davidparry.factory.specmcp.tools`. Source: [factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/SpecTools.java](../../../../factory-spec-mcp/src/main/java/com/davidparry/factory/specmcp/tools/SpecTools.java).

## The type

The spec tools of one project root, as MCP tool specifications. Names, descriptions and input schemas come from `spec-tools.json`, which keeps the definitions the factory was built against word for word; each name is bound here to its handler. Calls run one at a time, so a write never interleaves with another read or write of the same catalog, and a refusal comes back as an error result rather than a protocol error.

Public surface:

- `SpecTools(Path root)`: The tools for the project at `root`, a real path, with test runs off.
- `SpecTools(Path root, RunSettings settings)`: The tools for the project at `root`, a real path, running tests as `settings` allow.
- `static List<Tool> definitions()`: The tool definitions, in the order they are served.
- `List<SyncToolSpecification> specifications()`: Every tool, bound to its handler.
- `CallToolResult call(String name, Map<String, Object> arguments)`: Run the tool `name` with `arguments`.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. SpecTools uses `Logger` in this file.
- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. `SpecTools.specifications` uses `SyncToolSpecification`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. SpecTools uses `TypeReference` in this file.

## Training

1. What is `SpecTools` responsible for?
2. Which methods does `SpecTools` expose?
3. What does the test `theCatalogToolsKeepTheRecordedOrderAndTheProjectToolsFollow` cover?

### Answers

1. The spec tools of one project root, as MCP tool specifications.
2. `definitions`, `specifications`, `call`.
3. `theCatalogToolsKeepTheRecordedOrderAndTheProjectToolsFollow` in [factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/tools/SpecToolsTest.java](../../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/tools/SpecToolsTest.java) is the first test of `SpecTools`. It exercises the behavior named by that method: the catalog tools keep the recorded order and the project tools follow. Other tests in that file: `anUnknownToolOrAMalformedCallIsRefusedAsAResult`, `aReadyAskTellsHowToDeliverItAndAnOpenOneWhatIsOpen`, `validationReportsAnUnreadableCatalogAsItsOneIssue`, `aStructuralIssueIsRepairedInTheFileAndTheRestByRewording`, `anUnknownIdIsRefusedWithWhereToFindTheValidOnes`, `relativeIncludesWalkUpAndDownBetweenCatalogDirectories`.
