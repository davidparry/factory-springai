# ProjectFacts

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/ProjectFacts.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/ProjectFacts.java).

## The type

How each checkout the run opened builds and tests, as the spec server's `project_inspect` read it: its fingerprint, and each buildable unit with its ecosystem, build, code, test frameworks, layout, gaps and the recipes that close them. The run records the facts on the board before the setup step, and again after a setup changed a build; the newest entry wins. Every path is relative to the checkout's root.

Public surface:

- `ProjectFacts(List<Checkout> checkouts)`
- `static ProjectFacts none()`: No checkout: a run that named no repository, or whose checkouts were not opened.
- `static ProjectFacts newest(BoardView board)`: The newest facts the run recorded on `board`, or `none()`.
- `List<Target> testable()`: Every unit the factory sets up tests for and runs them in: a Java unit of a Maven or Gradle build.
- `List<Target> gaps()`: The testable units that still have a gap, which the setup step has to close.
- `Optional<Target> target(String repository, String unit)`: The unit `unit` of the checkout named `repository`.
- `String text()`: The facts as the testing agents read them.

Nested record `ProjectFacts.Checkout`: One checkout: its repository's name and URL, its source fingerprint, its units, and what the inspector noted.

- `Checkout(String repository, String url, String fingerprint, List<Unit> units, String note)`

Nested record `ProjectFacts.Unit`: One buildable unit, a Maven module or a Gradle project: its id, ecosystem and languages, its build, its base package, the first of its production and test types, its frameworks, its layout, what it lacks for tests, the recipes offered to close that, and whether the factory tests it.

- `Unit(String id, String ecosystem, List<String> languages, Build build, String basePackage, List<String> productionTypes, List<String> testTypes, List<Framework> frameworks, Layout layout, List<String> gaps, List<String> recipes, boolean testable)`

Nested record `ProjectFacts.Build`: How a unit builds: its build file, the wrapper or tool that runs it, and what this host lacks to run it.

- `Build(String file, String launcher, boolean runnable, List<String> missing)`

Nested record `ProjectFacts.Framework`: A framework the unit declares, of kind `unit`, `bdd` or `platform`, and whether its build runs it.

- `Framework(String id, String kind, boolean wired, List<String> evidence)`

Nested record `ProjectFacts.Layout`: Where a unit's production code, tests, test resources and features are, and its step definitions' package.

- `Layout(List<String> production, List<String> tests, List<String> testResources, String features, String glue)`

Nested record `ProjectFacts.Target`: A unit with the name of the checkout it is in.

- `Target(String repository, Unit unit)`

## Training

1. What is `ProjectFacts` responsible for?
2. Which methods does `ProjectFacts` expose?
3. What does the test `theNewestFactsOnTheBoardWinAndNoneReadsAsNoCheckout` cover?

### Answers

1. How each checkout the run opened builds and tests, as the spec server's `project_inspect` read it: its fingerprint, and each buildable unit with its ecosystem, build, code, test frameworks, layout, gaps and the recipes that close them.
2. `none`, `newest`, `testable`, `gaps`, `target`, `text`.
3. `theNewestFactsOnTheBoardWinAndNoneReadsAsNoCheckout` in [factory-core/src/test/java/com/davidparry/factory/domain/testing/ProjectFactsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/testing/ProjectFactsTest.java) is the first test of `ProjectFacts`. It exercises the behavior named by that method: the newest facts on the board win and none reads as no checkout. Other tests in that file: `onlyTestableUnitsAreTargetsAndOnlyThoseWithAGapNeedSetup`, `aBlankRepositoryNamesTheOnlyCheckoutAndOtherwiseTheNameMustMatch`, `theTextNamesEachCheckoutUnitBuildFrameworkLayoutGapAndRecipe`, `missingFieldsReadAsEmpty`.
