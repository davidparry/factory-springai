# TaskPlanGuard

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/TaskPlanGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/TaskPlanGuard.java).

## The type

What makes a task plan traceable: every task cites a requirement id the component draft cites.

Public surface:

- `static Optional<String> problem(TaskPlan plan, ComponentDraft draft)`: Why `plan` does not trace to `draft`, or empty when it does.

## Training

1. What is `TaskPlanGuard` responsible for?
2. Which methods does `TaskPlanGuard` expose?
3. What does the test `aMissingComponentDraftFails` cover?

### Answers

1. What makes a task plan traceable: every task cites a requirement id the component draft cites.
2. `problem`.
3. `aMissingComponentDraftFails` in [factory-core/src/test/java/com/davidparry/factory/domain/design/TaskPlanGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/TaskPlanGuardTest.java) is the first test of `TaskPlanGuard`. It exercises the behavior named by that method: a missing component draft fails. Other tests in that file: `tasksThatCiteIdsOnEveryComponentPass`, `aTaskCitingAnIdNoComponentCitesFailsNamingTheIdsItMayCite`.
