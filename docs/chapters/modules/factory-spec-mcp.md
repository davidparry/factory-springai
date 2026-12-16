# factory-spec-mcp

Maven module `com.davidparry:factory-spec-mcp`, packaged as a jar. Source: [factory-spec-mcp/pom.xml](../../../factory-spec-mcp/pom.xml).

## The module

Local stdio MCP server that reads and writes one checkout's requirements catalog, the only writer of that catalog.

Parent: [factory-springai](factory-springai.md).

Libraries: `io.modelcontextprotocol.sdk:mcp-core`, `io.modelcontextprotocol.sdk:mcp-json-jackson3`, `io.cucumber:gherkin`, `org.slf4j:slf4j-simple` (runtime), `com.tngtech.archunit:archunit-junit5` (test), `io.cucumber:cucumber-java` (test), `io.cucumber:cucumber-junit-platform-engine` (test), `io.cucumber:cucumber-picocontainer` (test) and `org.junit.platform:junit-platform-suite` (test).

Versions it sets: `mcp-sdk.version` `2.2.0`.

Packages:

- [`com.davidparry.factory.specmcp`](../specmcp/SpecMcpApplication.md), in The spec MCP server: 2 types
- [`com.davidparry.factory.specmcp.catalog`](../specmcp/catalog/Acceptance.md), in The spec MCP server: catalog files: 16 types
- [`com.davidparry.factory.specmcp.features`](../specmcp/features/FeatureDoc.md), in The spec MCP server: feature files: 5 types
- [`com.davidparry.factory.specmcp.rules`](../specmcp/rules/Asks.md), in The spec MCP server: validation and review: 5 types
- [`com.davidparry.factory.specmcp.tools`](../specmcp/tools/Arguments.md), in The spec MCP server: tools: 7 types

Files:

- [`src/main/resources/factory-spec-mcp.properties`](../../../factory-spec-mcp/src/main/resources/factory-spec-mcp.properties): The version the spec MCP server gives in its handshake, filled in by the build. Read by [pom.xml](../../../factory-spec-mcp/pom.xml).
- [`src/main/resources/simplelogger.properties`](../../../factory-spec-mcp/src/main/resources/simplelogger.properties): Logging for the spec MCP server.
- [`src/main/resources/spec-tools.json`](../../../factory-spec-mcp/src/main/resources/spec-tools.json): Read by [McpConformanceTest](../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/McpConformanceTest.java) and [SpecTools](../specmcp/tools/SpecTools.md).
- [`src/test/resources/conformance/ask-decomposition.feature`](../../../factory-spec-mcp/src/test/resources/conformance/ask-decomposition.feature): An ask keeps a request in the user's own words, the requirements derived from it point back at it, and it is ready for implementation only when every one of them is accepted.
- [`src/test/resources/conformance/feature-reading.feature`](../../../factory-spec-mcp/src/test/resources/conformance/feature-reading.feature): feature\_list and feature\_read find the project's feature files and parse them into a plain structure, so scenarios and their requirement tags are visible without reading raw Gherkin.
- [`src/test/resources/conformance/requirement-refinement.feature`](../../../factory-spec-mcp/src/test/resources/conformance/requirement-refinement.feature): refine\_requirement calls out vague wording with specific findings, one rung above structural validation, so a valid but poor requirement is reworded before any code exists.
- [`src/test/resources/conformance/spec-includes.feature`](../../../factory-spec-mcp/src/test/resources/conformance/spec-includes.feature): The root requirements.json is the catalog's entry point and may include spec files nested any number of levels deep, and every change is written back to the file the requirement lives in.
- [`src/test/resources/conformance/spec-reading.feature`](../../../factory-spec-mcp/src/test/resources/conformance/spec-reading.feature): list\_requirements lists every requirement with the file it lives in, and get\_requirement shows one with where its scenario, steps, test and code go, so every next action starts from the spec.
- [`src/test/resources/conformance/spec-validation.feature`](../../../factory-spec-mcp/src/test/resources/conformance/spec-validation.feature): validate\_spec reports each structural problem of the catalog as an exact, actionable issue, so only a usable spec is turned into scenarios and code.
- [`src/test/resources/recorded/existing-sequence.json`](../../../factory-spec-mcp/src/test/resources/recorded/existing-sequence.json): Read by [RecordedSequencesTest](../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/RecordedSequencesTest.java).
- [`src/test/resources/recorded/factory-sequence.json`](../../../factory-spec-mcp/src/test/resources/recorded/factory-sequence.json): Read by [RecordedSequencesTest](../../../factory-spec-mcp/src/test/java/com/davidparry/factory/specmcp/RecordedSequencesTest.java).

Test sources: 32 files under `src/test/java` and 0 under `src/integration/java`.

Plugins:

- `spring-boot-maven-plugin`
- `jacoco-maven-plugin`

## Training

1. What does the `factory-spec-mcp` module hold?
2. Which project modules does `factory-spec-mcp` use?
3. Which plugins does `factory-spec-mcp` configure?

### Answers

1. Local stdio MCP server that reads and writes one checkout's requirements catalog, the only writer of that catalog.
2. None. It uses libraries only.
3. `spring-boot-maven-plugin`, `jacoco-maven-plugin`.
