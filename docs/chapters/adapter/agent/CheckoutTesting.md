# CheckoutTesting

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutTesting.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutTesting.java).

## The type

Testing setup, scenarios, tests and reviews in a run's checkouts.

Package-private and protected members:

- `ProjectFacts inspect(BoardView board)`
- `void rememberFacts(BoardView board, ProjectFacts facts)`
- `List<SpecRequirement> written(BoardView board)`
- `void beginTests(BoardView board, StepKey step)`
- `void takeBack(BoardView board, StepKey step)`: Restores the journal `step` keeps for each checkout the run's facts name, then removes its folder.
- `void endTests(BoardView board)`
- `List<String> applySetup(BoardView board, TestSetupPlan plan)`: Applies each choice through its checkout's spec server, after copying the unit's build file and test resources, the files a recipe changes; the server reports each file it wrote.
- `void writeScenarios(BoardView board, ScenarioDraft draft)`
- `void writeTests(BoardView board, RedTests tests)`
- `List<String> undefinedSteps(BoardView board, ScenarioDraft draft)`
- `TestRun runTests(BoardView board, ProjectFacts.Target target, String kind)`: A refused run takes back what the attempt wrote, as a refused write does.
- `boolean typeExists(BoardView board, ProjectFacts.Target target, String type)`: Whether the type's Java source is under one of the unit's production roots, in its checkout as it is now.
- `String outline(BoardView board, ProjectFacts.Target target, List<String> packages, List<String> types)`: The spec server's outline of the unit, as the JSON it replies with, or why it gave none.
- `void recordReview(BoardView board, List<String> resolved)`: Rewrites the end of each design checkout's technical design, which the design step wrote, if it is there.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **MCP Java SDK.** The Model Context Protocol, client and server. The factory calls clone_repository on the local git server for the checkout the catalog tools then write, and factory-spec-mcp serves each checkout's catalog tools on the SDK's own stdio server, without Spring. CheckoutTesting uses `McpSyncClient` in this file.

## Training

1. What is `CheckoutTesting` responsible for?
2. Which package-private or protected methods does `CheckoutTesting` declare?
3. Which project types use `CheckoutTesting`?

### Answers

1. Testing setup, scenarios, tests and reviews in a run's checkouts.
2. `inspect`, `rememberFacts`, `written`, `beginTests`, `takeBack`, `endTests`, `applySetup`, `writeScenarios`, `writeTests`, `undefinedSteps`, `runTests`, `typeExists`, `outline`, `recordReview`.
3. [CheckoutSessions](CheckoutSessions.md).
