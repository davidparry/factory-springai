# TraceabilityGuard

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/TraceabilityGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/TraceabilityGuard.java).

## The type

What makes a traceability report true: it covers exactly the requirement ids the component draft cites, and every task of the plan cites one of them.

Public surface:

- `static Optional<String> problem(TraceabilityReport report, ComponentDraft draft, TaskPlan plan)`: Why `report` does not match `draft` and `plan`, or empty when it does.

## Training

1. What is `TraceabilityGuard` responsible for?
2. Which methods does `TraceabilityGuard` expose?
3. What does the test `aMissingComponentDraftFails` cover?

### Answers

1. What makes a traceability report true: it covers exactly the requirement ids the component draft cites, and every task of the plan cites one of them.
2. `problem`.
3. `aMissingComponentDraftFails` in [factory-core/src/test/java/com/davidparry/factory/domain/design/TraceabilityGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/TraceabilityGuardTest.java) is the first test of `TraceabilityGuard`. It exercises the behavior named by that method: a missing component draft fails. Other tests in that file: `aReportThatDropsADraftRequirementIdFails`, `aReportIdThatIsNotOnTheDraftFails`, `aTaskWhoseRequirementIdIsNotOnTheDraftFails`, `aMatchingReportPasses`.
