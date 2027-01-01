# ProjectCalls

Package `com.davidparry.factory.adapter.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/readiness/ProjectCalls.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/readiness/ProjectCalls.java).

## The type

The calls the factory makes on a checkout's spec server for the testing steps, through `McpCalls` as `SpecCalls` makes its own: it inspects how the project builds and tests, applies a setup recipe to a unit, creates a feature file and adds a scenario to it, writes a test source and a stub, adds stub methods to a type that exists, lists the steps no step definition matches, outlines a unit's code for the review, runs a unit's tests, and marks delivered requirements implemented. No agent is given these tools to write or run. A reply the server marks as an error, or one that is not its JSON, is `SpecCalls.Refused`, in the server's own words.

Public surface:

- `static SecurityEvidence security(McpSyncClient client, String repository, AgentId step, AgentObserver observer)`: The security evidence `security_inspect` reads of `repository`.
- `static ProjectFacts.Checkout inspect(McpSyncClient client, String repository, String url, AgentId step, AgentObserver observer)`: The checkout of `repository`, cloned from `url`, as `project_inspect` reads it.
- `static Applied apply(McpSyncClient client, TestSetupPlan.Choice choice, AgentId step, AgentObserver observer)`: Applies `choice`'s recipe to its unit, with the options the choice gives and the recipe's defaults for the rest.
- `static void feature(McpSyncClient client, String path, String name, AgentId step, AgentObserver observer)`: Creates the feature file `path`, relative to the checkout, with its Feature line.
- `static void scenario(McpSyncClient client, String feature, ScenarioDraft.Scenario scenario, AgentId step, AgentObserver observer)`: Adds `scenario` to the feature file `feature`, tagged with its requirement's id.
- `static void source(McpSyncClient client, String unit, String path, String content, AgentId step, AgentObserver observer)`: Writes the new test source `path` of `unit`; the server refuses a file that is there already.
- `static String stub(McpSyncClient client, String unit, RedTests.Stub stub, AgentId step, AgentObserver observer)`: Writes `stub` as a new production type of `unit`; its path, relative to the checkout.
- `static String members(McpSyncClient client, String unit, RedTests.Members members, AgentId step, AgentObserver observer)`: Adds the methods of `members` to its type, which exists in `unit`; the type's path, relative to the checkout.
- `static List<String> undefined(McpSyncClient client, String unit, List<String> features, AgentId step, AgentObserver observer)`: Each step of `features`, feature files of `unit`, that no step definition matches, as its feature, scenario and step, and each step definition or file the server could not read.
- `static String outline(McpSyncClient client, String unit, List<String> packages, List<String> types, AgentId step, AgentObserver observer)`: The conventions of `unit`'s languages and frameworks and the outline of its files in `packages` or declaring one of `types`, as the JSON `source_outline` replies with.
- `static TestRun run(McpSyncClient client, String repository, String unit, String kind, AgentId step, AgentObserver observer)`: Runs the tests of `unit` in the checkout of `repository`, as a run of `kind`.
- `static void markImplemented(McpSyncClient client, String id, AgentId step, AgentObserver observer)`: Marks a requirement implemented only when the spec server confirms its write.

Nested record `ProjectCalls.Applied`: What a recipe added to a unit's build, and every file the server wrote, relative to the checkout.

- `Applied(List<String> added, List<String> changed)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. `ProjectCalls.security` uses `McpSyncClient`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. ProjectCalls uses `JsonNode` in this file.

## Training

1. What is `ProjectCalls` responsible for?
2. Which methods does `ProjectCalls` expose?
3. What does the test `anInspectionIsEachUnitWithItsBuildCodeFrameworksLayoutGapsAndRecipes` cover?

### Answers

1. The calls the factory makes on a checkout's spec server for the testing steps, through `McpCalls` as `SpecCalls` makes its own: it inspects how the project builds and tests, applies a setup recipe to a unit, creates a feature file and adds a scenario to it, writes a test source and a stub, adds stub methods to a type that exists, lists the steps no step definition matches, outlines a unit's code for the review, runs a unit's tests, and marks delivered requirements implemented.
2. `security`, `inspect`, `apply`, `feature`, `scenario`, `source`, `stub`, `members`, `undefined`, `outline`, `run`, `markImplemented`.
3. `anInspectionIsEachUnitWithItsBuildCodeFrameworksLayoutGapsAndRecipes` in [factory-core/src/test/java/com/davidparry/factory/adapter/readiness/ProjectCallsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/readiness/ProjectCallsTest.java) is the first test of `ProjectCalls`. It exercises the behavior named by that method: an inspection is each unit with its build code frameworks layout gaps and recipes. Other tests in that file: `aRecipeTakesOnlyTheOptionsTheChoiceGivesAndReportsWhatItAddedAndWrote`, `aFeatureFileAScenarioATestSourceAndAStubAreWrittenAsTheServerTakesThem`, `theUndefinedStepsAreEachMissingStepAndEachUnreadableDefinition`, `aRunIsItsStatusCountsAndOutcomesAndARunThisHostCannotMakeIsUnverified`, `aRefusedCallIsRefusedInTheServersWords`, `aSecurityScanPrefixesEachFindingWithTheRepository`, `markingDeliveryRequiresTheNamedRequirementItsImplementedStatusAndAWrite`.
