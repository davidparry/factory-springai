# package-info

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/package-info.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/package-info.java).

## The type

The testing steps after the technical design: their structured outputs, the guards that check them, and the facts and runs they are judged by. `ProjectFacts` is how each checkout builds and tests, as the spec server inspected it, and `TestRun` one run of a unit's tests on the factory host, or the run a person has to confirm where the host cannot run them. `TestSetupPlan` chooses a recipe for each unit with a gap, and `TestSetupGuard` fails a choice the facts did not offer or a gap left open; `ScenarioDraft` is the Gherkin scenarios, and `ScenarioGuard` fails one outside a unit's features directory, one without a Given, a When and a Then, or a criterion of a requirement this run wrote that no scenario covers; `RedTests` is the unit tests, the stubs they call and the methods they add to types that exist, and `RedTestsGuard` fails a file outside a unit's test sources, a stub of a type that already exists, or a requirement with no tagged test. `RedCheck` judges the factory's run of those tests: RED only when every test written fails for the missing production code and no other test starts failing. `TestingBrief` is what the three testing agents are shown. `ArchitectureReview` is the review of what they wrote, against the requirements, the design and the code that is there, shown as a `ReviewBrief`; `ArchitectureReviewGuard` fails a finding that points at nothing this run wrote, cites a requirement it did not write, or names as its home a type the unit does not have.

Types in this package:

- [ArchitectureReview](ArchitectureReview.md)
- [ArchitectureReviewGuard](ArchitectureReviewGuard.md)
- [ProjectFacts](ProjectFacts.md)
- [ProjectSessions](ProjectSessions.md)
- [RedCheck](RedCheck.md)
- [RedFailureReview](RedFailureReview.md)
- [RedTests](RedTests.md)
- [RedTestsGuard](RedTestsGuard.md)
- [ReviewBrief](ReviewBrief.md)
- [ScenarioDraft](ScenarioDraft.md)
- [ScenarioGuard](ScenarioGuard.md)
- [SpecRequirement](SpecRequirement.md)
- [TestRun](TestRun.md)
- [TestSetupGuard](TestSetupGuard.md)
- [TestSetupPlan](TestSetupPlan.md)
- [TestTargets](TestTargets.md)
- [TestingBrief](TestingBrief.md)

## Training

1. What is the package `com.davidparry.factory.domain.testing` for?
2. Which types does it hold?

### Answers

1. The testing steps after the technical design: their structured outputs, the guards that check them, and the facts and runs they are judged by.
2. `ArchitectureReview`, `ArchitectureReviewGuard`, `ProjectFacts`, `ProjectSessions`, `RedCheck`, `RedFailureReview`, `RedTests`, `RedTestsGuard`, `ReviewBrief`, `ScenarioDraft`, `ScenarioGuard`, `SpecRequirement`, `TestRun`, `TestSetupGuard`, `TestSetupPlan`, `TestTargets`, `TestingBrief`.
