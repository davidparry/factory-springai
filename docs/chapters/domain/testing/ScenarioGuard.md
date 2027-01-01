# ScenarioGuard

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/ScenarioGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/ScenarioGuard.java).

## The type

Checks the scenario draft. Every feature file ends in `.feature` and holds at least one scenario, each named once, with a Given, a When and a Then, every step one Gherkin line. Against the board, each feature is in the features directory of a unit the factory tests, each scenario cites a requirement this run wrote and one of its criteria by number, and every criterion of those requirements has a scenario. All missing criteria are reported together so one repair can address them. A draft that breaks a rule fails the attempt as `schema-invalid`.

Public surface:

- `CheckId CHECK = new CheckId("scenario-guard")`: The id a pack's `required-checks` and a profile's rules name this guard by.
- `ScenarioGuard(Function<BoardView, List<SpecRequirement>> written)`: A guard that reads the requirements this run wrote through `written`.
- `Set<CheckId> checks()`
- `ScenarioDraft verify(ScenarioDraft output)`
- `ScenarioDraft verify(ScenarioDraft output, BoardView board)`

## Training

1. What is `ScenarioGuard` responsible for?
2. Which methods does `ScenarioGuard` expose?
3. What does the test `aDraftThatCoversEveryCriterionInTheFeaturesDirectoryPasses` cover?

### Answers

1. Checks the scenario draft.
2. `checks`, `verify`.
3. `aDraftThatCoversEveryCriterionInTheFeaturesDirectoryPasses` in [factory-core/src/test/java/com/davidparry/factory/domain/testing/ScenarioGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/testing/ScenarioGuardTest.java) is the first test of `ScenarioGuard`. It exercises the behavior named by that method: a draft that covers every criterion in the features directory passes. Other tests in that file: `requirementsInACheckoutWithNoTestableUnitNeedNoScenario`, `theShapeOfTheDraftIsCheckedWithoutTheBoard`, `eachScenarioNeedsANameItsRequirementAndCriterionAndAGivenAWhenAndAThen`, `eachFeatureSitsInTheFeaturesDirectoryOfATestableUnit`, `eachScenarioCitesACriterionOfARequirementThisRunWroteAndEveryCriterionIsCovered`, `aRepairIsToldAboutEveryMissingCriterionAtOnce`.
