# TestTargets

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/TestTargets.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/TestTargets.java).

## The type

How the testing guards find a unit the factory tests and the requirements its checkout covers.

Package-private and protected members:

- `static Optional<ProjectFacts.Target> testable(ProjectFacts facts, String repository, String unit)`: The unit `unit` of `repository`, when the factory sets up and runs its tests.
- `static List<SpecRequirement> tested(ProjectFacts facts, List<SpecRequirement> requirements)`: The requirements written in a checkout with a unit the factory tests, which the tests have to cover.
- `static Optional<SpecRequirement> find(List<SpecRequirement> requirements, String repository, String id)`: The requirement `id` written in `repository`.
- `static String ids(List<SpecRequirement> requirements, String repository)`: The ids written in `repository`, for a message that asks for one of them.

## Training

1. What is `TestTargets` responsible for?
2. Which package-private or protected methods does `TestTargets` declare?
3. Which project types use `TestTargets`?

### Answers

1. How the testing guards find a unit the factory tests and the requirements its checkout covers.
2. `testable`, `tested`, `find`, `ids`.
3. [ArchitectureReviewGuard](ArchitectureReviewGuard.md), [RedTestsGuard](RedTestsGuard.md), [ScenarioGuard](ScenarioGuard.md) and [TestSetupGuard](TestSetupGuard.md).
