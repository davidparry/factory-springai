# Writing failing tests

A caller posted the pet adoption requirements. The screen let them through, the survey recorded `petstore`, an assured run reviewed that picture at baseline, readiness stored `READY`, the catalog wrote the requirements, a person confirmed them, and design selected a component option, passed the design review and the design checkpoint, and wrote the technical design. The run's checkout is a Maven project with production code and no tests.

## The whole pass, in order

An assured run walks this chain. This lesson is the test branch.

1. A caller posts the requirements. The screen reads them. `architecture.survey` records the checkout. `security.review` at baseline reads that picture.
2. `readiness` judges the requirements. `requirements.catalog` writes them. A person confirms the catalog.
3. `design.components`, alternatives security, `architecture.select`, risks, the task plan, traceability, `architecture.design-review`, the design checkpoint, `design.technical`.
4. `tests.setup`, `tests.scenarios`, `tests.unit` until RED, `architecture.review`.
5. Delivery: `development.implement`, `build.check`, the code checkpoint, `development.validate`, `architecture.delivery-review`.
6. Acceptance. A verified delivery then marks this run's requirements implemented. The run completes. The checkout holds the finished project.

The test branch sets up unit tests and Cucumber, writes a scenario for each acceptance criterion, and writes unit tests tied to those scenarios, with empty production stubs or methods for them to call. Every new test has to fail for the missing behavior. An architecture review reads the round against the requirements, the design, and the code. It can send the scenarios or the tests back; accepting the RED round opens [verified development](asdlc-delivery.md), which implements, builds, reviews the applied code, validates, takes the delivery review, then acceptance, and only then marks the verified requirements implemented.

[FactoryRoute](chapters/adapter/graph/FactoryRoute.md) runs `tests.setup` once after `design.technical`, then `tests.scenarios`, `tests.unit` and `architecture.review` in rounds the review closes, and like the design steps they wait until a person has confirmed the catalog. The agents only read. They get the spec server's reads of the requirements and of the project, `tests.unit` and the review also its reads of the code, and no tool that writes a file or runs a command. [TestingSteps](chapters/adapter/graph/TestingSteps.md) makes every write and every test run through the checkout's spec server, so a model cannot report a run that did not happen, and what a failed attempt wrote is taken back. [Test branch](chapters/files/features/test-branch-feature.md) is the specification.

## What the spec server knows about a project

`project_inspect` reads the checkout against the data definitions in factory-spec-mcp's `project/signatures.json`. They say how to recognize each ecosystem by its build files, where its code, tests and features go, how to tell each test framework from the build file and the test sources, and how to run the tests. Maven and Gradle are described in full. npm, Python, Go, Cargo and .NET are recognized and their frameworks named, but the factory neither sets them up nor runs them, so none of their units is one the factory tests.

For each unit, a Maven module or a Gradle project, the facts give its build file, the wrapper or build tool that runs it, its base package, the frameworks it declares and whether the build runs each one, and its gaps:

- `unit-missing`: no unit-test framework is declared.
- `unit-not-wired`: one is declared, but nothing in the build runs it.
- `bdd-missing`: no Cucumber framework is declared.
- `bdd-not-wired`: Cucumber is declared, but nothing in the build runs it.

The facts also name the recipes that close each gap, such as `maven-junit-jupiter` and `maven-cucumber`, and what this host lacks to run the tests, such as a JDK or the build tool. The setup agent chooses from these facts rather than reading the build file itself. The factory records them on the board as the `project` slice. It also remembers them in the application context as a pinned proposition, `toolchain:<url>`, which a changed build file supersedes ([ProjectMemory](chapters/adapter/readiness/ProjectMemory.md)).

## The setup step

`tests.setup` inspects every checkout, and the screen reads the facts before any prompt does, because they come from the client's repository. Each unit the factory tests runs its tests once before anything changes: the baseline. When no unit has a gap, the step succeeds without calling the model. That is also what happens on a run with no checkout. An assured run then takes the acceptance checkpoint and completes; an unassured run completes after setup.

Otherwise the decision model chooses a recipe for each unit with a gap, and says whether a Spring Boot unit should get Cucumber's Spring support. It is shown the requirements and the facts, not the technical design, which has no bearing on a recipe and would only crowd the judge's small window. [TestSetupGuard](chapters/domain/testing/TestSetupGuard.md) accepts only a recipe the facts offered that unit, chosen once, and a glue package under the unit's base package, and every unit with a gap has to get a recipe. The spec server then applies the recipes. It adds the BOMs and the dependencies to the build file, at the versions the factory itself is built with, and writes the Cucumber runner and, for Spring, the context configuration.

The factory inspects again, and a gap left open fails the attempt as `setup-incomplete`. It runs the tests again, and a build that no longer compiles, or a test that fails now and passed in the baseline, fails the attempt as `setup-broke-build`. Either failure takes back what the attempt wrote, and the step tries again with the failure as its note.

## The scenario step

`tests.scenarios` covers the requirements this run wrote in a checkout the factory tests: the business requirements under the confirmed ask, and the technical design's. When there are none, it succeeds without calling the model. The design model writes Gherkin scenarios, and [ScenarioGuard](chapters/domain/testing/ScenarioGuard.md) checks them:

- Each feature file is in the features directory of a unit the factory tests.
- Each scenario has a Given, a When and a Then, and cites a requirement this run wrote and one of its criteria by number.
- Every criterion of those requirements has a scenario.

The spec server writes the feature files, each scenario tagged with its requirement's id, such as `@REQ-002`, and runs `validate_spec`. A refusal takes back the files and fails the attempt as `spec-refused`.

## The unit step

`tests.unit` writes the unit tests, the step definitions the scenarios need, and what the tests call that does not exist yet, named as the technical design names it: an empty production stub for a new class, and for a class the unit has, the methods the tests call on it. Each stub member and each added method throws `UnsupportedOperationException("not implemented: …")`. Before it writes, the agent can read the code: `source_outline` gives the unit's conventions and the declarations of its sources, and `source_read` the lines of one source, so a behavior on data a class already holds goes on that class rather than on a new one. [RedTestsGuard](chapters/domain/testing/RedTestsGuard.md) checks the reply before anything is written:

- Each test file is a Java source under a test root of a unit the factory tests.
- Every requirement has a unit test tagged `@Tag("REQ-…")`.
- A stub is only of a type the unit does not have yet.
- Methods are added to a type in one entry, never to a new stub, whose methods are in the stub.

The spec server writes the stubs, then the methods, then the tests. It adds a method only to a class, an interface or a record that is there, and refuses one whose name and parameter types the type declares already, which fails the attempt as `spec-refused`. The factory then asks it which steps of the scenarios no step definition matches, matched the way Cucumber JVM matches them. A step left undefined fails the attempt as `tests-not-red`, because its scenario could not run.

Then the factory runs each unit's tests and uses [RedCheck](chapters/domain/testing/RedCheck.md) to compare the results with the baseline. To continue as RED:

- The build compiled.
- Every test the step wrote ran and failed, and its outcome wasn't already reported in the baseline.
- Every requirement has such a test.
- No old test regressed or is still failing from the baseline.
- The decision model reviews the results and drafted test sources and confirms the failures are due to missing new behavior.

The missing code shows as the stub's `not implemented` exception, wrapped or not, or as a failed assertion. Wrapped means the exception a failure's stack trace started from: when a stub's constructor throws, Cucumber cannot create the step definitions and reports an exception of its own, `Could not invoke step` under Spring, and the spec server reads the stub's exception from the bottom of the trace. Any other failure is a mistake in the test, such as a `NullPointerException` in its setup, and so is a new test that passes. Either fails the attempt as `tests-not-red` and takes back what it wrote, and the next attempt is told which tests failed and how. A RED run replaces the agent's success with one whose output carries the run, and the run is recorded on the board in the `test-runs` slice.

## How a test run is made

The spec server runs a unit's tests with the command the data definitions give and nothing an agent wrote. It uses the project's wrapper, `./mvnw` or `./gradlew`, when the project has one, and otherwise `mvn` or `gradle`. Both run `clean test` to remove compiled tests and copied scenarios from superseded rounds, even when they are already gone from source. Gradle bypasses its build cache; Maven uses `-fae -Dmaven.test.failure.ignore=true`, so a failing module does not hide the others. No shell starts the build on the host. By default the build runs in a hardened `docker run --rm`: `--network none` on the test run, a non-root user, CPU, memory and PID limits, dropped capabilities and `no-new-privileges`. Only the checkout is mounted. Dependencies are fetched with the network into `.spec/deps` of that checkout while the build files still match the last fetch, including the baseline before setup and the run after recipes change those files. The fetch runs Maven `clean verify` with test failures ignored, or Gradle `check` with tests skipped, so the cache holds the Surefire providers and package plugins a later offline verification needs; later RED and GREEN runs are offline against that cache, so a later run cannot write a shared host cache. Images are `maven:3.9.11-eclipse-temurin-25` and `gradle:9.1.0-jdk25`. Host execution is an explicit opt-in, `factory.tests.run.sandbox=host`. The host process environment holds only what Docker or a build tool needs: `PATH`, `HOME`, the user and the locale, `TMPDIR`, `JAVA_HOME`, the Maven and Gradle homes, and the Docker client variables. It never holds the factory's secrets. The build is stopped, with the container and every process it started, after `factory.tests.run.timeout`: 4 minutes by default, which ends inside the 5-minute step deadline. The JUnit XML reports give the counts and each test's outcome, and the server logs each run's phase in the checkout's `.spec/state.json`.

When `factory.tests.run.enabled` is off, as in deployed Cloud Foundry, or Docker is missing, or host execution has no JDK or build tool, the factory records the test run as unverified. The laptop launcher `ops/local/run.sh` enables execution by default. Without results the decision model is not called. A person can inspect the tests and stubs and reproduce RED on a capable host, but that decision is not recorded build evidence for a delivery candidate. An unavailable check does not allow verified completion.

Running a client's build runs its code: its build plugins, its tests, and whatever the wrapper downloads. The container, the cleared environment, the timeout and the switch limit what that code can reach. Host execution, when opted in, still runs as the factory's user. [Factory gaps](factory-gaps.md) tracks it.

## The architecture review

`architecture.review` reads the round as the application's architect would: the scenarios against the requirements this run wrote, the tests against the scenarios, and the stubs and methods against the technical design and the code they land in. The factory adds an outline of that code to its brief. For each unit, `source_outline` gives the conventions for its languages and frameworks, from factory-spec-mcp's `project/architecture.json`, and the declarations of the sources in the packages the stubs, methods and tests are in, and of the types the methods go on. The outline comes from the client's repository, so the screen reads it first. The agent can read more with `source_read`. It is also told every finding of the [design review](asdlc-design.md#design-review-rounds), each marked as changed by the next design round or let stand by a person, and checks that the code was written to the design those findings left. It asks only for changes the requirements, the design or the layout of the code call for, not for matters of taste.

The review approves, or it asks for changes with findings. Each finding names what it is about, a scenario, a stub, a method or a test, the requirement it concerns, the problem and the change:

- A scenario finding says the scenario misstates a rule (`misstated-rule`), leaves one out (`missing-rule`), or adds behavior nobody asked for (`extra-behavior`).
- A code finding says the code belongs on a type that exists (`belongs-on-existing-type`), duplicates code that exists (`duplicates-existing`), sits in the wrong place (`wrong-place`), breaks the layering (`breaks-layering`), departs from the design (`design-mismatch`), or that a test is not tied to its scenario (`test-not-tied`). The first two name, as the finding's home, the type the code belongs on.

[ArchitectureReviewGuard](chapters/domain/testing/ArchitectureReviewGuard.md) checks that each finding points at what this run wrote: a scenario as its feature file's path, `#` and its name, a stub as its type, a method as its type, `#` and its name, and a test as its file's path, for a requirement this run wrote. A home has to be a production type the unit has. The guard checks references, not meaning: whether a scenario misstates its rule is the model's judgment. The screen then reads the findings, because they quote the client's code and later prompts carry them. A refusal takes the review back and escalates the run.

### Sending a step back

A review that asks for changes opens the next round. A scenario finding sends the run back to `tests.scenarios`, and then to `tests.unit`; findings about the code alone send it back to `tests.unit`. Before each step of the new round runs, the factory takes back what the rounds it replaces wrote, newest first, from the journal it keeps beside the checkout for each step and round: a file a round created is removed, and a file it changed, such as a class it added a method to, is restored. The step gets the findings about it as notes, and the review gets all of them when it reads the new round.

`factory.runs.max-review-rounds` bounds the rounds. A review on the last round that still asks for changes is marked `final`, and the review pack's `output` rule asks a person. Approve lets the test round stand; it does not skip the delivery gates. Needs-info has the review read it again with the person's note, for instance on why a finding does not apply. Reject ends the run. A scenario or test finding during delivery can also return to this branch, and the changed tests need fresh RED evidence and review.

When a review approves, and a design review or an earlier round of this review asked for changes, the factory ends `design/technical-design.md` with an `## Architecture review` section listing what each found, the design rounds first and then the test rounds, so the design keeps why the code went where it did. It replaces the section the technical design wrote with the design rounds alone.

## What the steps do not check

The guards check form and coverage: a scenario for every criterion, a tagged test for every requirement, and a run that fails for the missing code. The architecture review reads whether a scenario says what its criterion means and whether a unit test asserts the behavior its scenario describes, but that is a model's judgment. Its guard checks that each finding points at something this run wrote, not that the finding is right. RED is evidence that the new tests can fail, not that the behavior works. The [delivery branch](asdlc-delivery.md) is responsible for making the same tests pass, reviewing the applied code, and marking only verified requirements implemented after the acceptance checkpoint.

## What you see

After `design.technical`, the run page shows the test branch through `architecture.review`, and a step the review sent back holds the attempts of each round. The board's `project` slice holds the facts before and after the setup. The `test-runs` slice holds the baseline, setup and RED runs, each with its counts and every test's outcome. In the RED checkout, before delivery changes it:

- The build file has JUnit and Cucumber.
- `src/test/resources/features` has a feature file tagged with each requirement.
- The test sources hold the tests, the step definitions and the runner.
- The stubs sit under the production sources, and a method the tests call on a class that exists is in that class.
- After a send-back by either review, `design/technical-design.md` ends with the `## Architecture review` section.

A run with no checkout shows `tests.setup` succeeded with no recipe chosen, and no other testing step. An assured run then records the acceptance checkpoint before it completes. A testable checkout that reaches an accepted RED round continues through implement, build, the code checkpoint, validate, the delivery review and acceptance. A verified delivery then marks this run's requirements implemented. The checkout holds the finished project.

## Exercise

The unit step's run for `REQ-002` compiles. `AdoptionsTest.adoptsAnAvailablePet` fails with `UnsupportedOperationException: not implemented: Adoptions.adopt`. `PetTest.namesThePet`, which passed in the baseline, now fails with a `NullPointerException`.

Decide whether the run is RED, and what happens to what the step wrote.

### Answer

It is not RED. The new test fails for the missing code, but a test that passed in the baseline now fails, which RedCheck counts as a mistake in what the step wrote. RedCheck names `PetTest.namesThePet`, and the attempt fails as `tests-not-red`. Its stubs and tests are taken back, the feature files the scenario step wrote stay, and the next attempt is told which test broke and how. When the retries are spent, the unit pack's `failed` rule asks a person.
