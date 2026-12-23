# ProjectSessions

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/ProjectSessions.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/ProjectSessions.java).

## The type

The run's checkouts as the testing steps work in them, each through its own spec server. The factory makes every write and every test run here; the testing agents only read. Each write is noted under the step and round that `beginTests` began, in a journal kept beside the checkouts, so `takeBack` restores what that step and round wrote, even after a restart, until `endTests` drops the journals once the chain is done. A write the server refuses takes back what the step wrote and fails it. On a run without checkouts there are no facts, no requirement was written, nothing is written, and a test run is one this host did not make.

Public surface:

- `default ProjectFacts inspect(BoardView board)`: How every checkout the run opened builds and tests, as its spec server inspects it now.
- `default void rememberFacts(BoardView board, ProjectFacts facts)`: Pins each checkout's facts in long-term memory, once the run has recorded them on `board`.
- `default List<SpecRequirement> written(BoardView board)`: The requirements this run wrote: each one derived from an ask the catalog step recorded, business or technical.
- `default void beginTests(BoardView board, StepKey step)`: Notes the writes that follow under `step`, after taking back what an earlier attempt of the same step and round left, so a rerun starts from the checkout the step first found.
- `default void takeBack(BoardView board, StepKey step)`: Takes back what `step` wrote: each changed file as it was, and each new file removed.
- `default void endTests(BoardView board)`: Drops every journal the run's testing steps kept, leaving the checkouts as they wrote them.
- `default List<String> applySetup(BoardView board, TestSetupPlan plan)`: Applies each choice's recipe to its unit; one line per choice, naming what it added and the files it wrote.
- `default void writeScenarios(BoardView board, ScenarioDraft draft)`: Writes each feature file of `draft` that is not there yet, then its scenarios, and validates the catalog.
- `default void writeTests(BoardView board, RedTests tests)`: Writes the stubs of `tests`, then the methods it adds to types that exist, then its test sources.
- `default List<String> undefinedSteps(BoardView board, ScenarioDraft draft)`: Each step of `draft`'s feature files that no step definition matches, or that could not be read.
- `default TestRun runTests(BoardView board, ProjectFacts.Target target, String kind)`: Runs the tests of `target`, recorded as a run of `kind`.
- `default String deliveryFingerprint(BoardView board)`: Fingerprints the working inputs, or returns blank when the checkout adapter cannot attest to them.
- `default String outline(BoardView board, ProjectFacts.Target target, List<String> packages, List<String> types)`: The conventions of `target`'s languages and frameworks and an outline of its code in `packages` and of `types`, as its spec server reads them, or why it could not.
- `default boolean typeExists(BoardView board, ProjectFacts.Target target, String type)`: Whether the source of the Java type `type` is in one of the production roots of `target`'s unit.
- `default void recordReview(BoardView board, List<String> resolved)`: Ends each checkout's `design/technical-design.md` with an `## Architecture review` section listing `resolved`, the findings that sent the design or the tests back before a review approved them, and those a person let stand, in place of the section an earlier call wrote.

Implemented by [SessionRepositories](../readiness/SessionRepositories.md).

## Training

1. What is `ProjectSessions` responsible for?
2. Which methods does `ProjectSessions` expose?
3. What does the test `withoutCheckoutsNothingIsInspectedOrWrittenAndARunIsUnverified` cover?

### Answers

1. The run's checkouts as the testing steps work in them, each through its own spec server.
2. `inspect`, `rememberFacts`, `written`, `beginTests`, `takeBack`, `endTests`, `applySetup`, `writeScenarios`, `writeTests`, `undefinedSteps`, `runTests`, `deliveryFingerprint`, `outline`, `typeExists`, `recordReview`.
3. `withoutCheckoutsNothingIsInspectedOrWrittenAndARunIsUnverified` in [factory-core/src/test/java/com/davidparry/factory/domain/testing/ProjectSessionsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/testing/ProjectSessionsTest.java) is the first test of `ProjectSessions`. It exercises the behavior named by that method: without checkouts nothing is inspected or written and a run is unverified.
