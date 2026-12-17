# TaskPlanGuard

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/TaskPlanGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/TaskPlanGuard.java).

## The type

Checks the design-task-plan agent's tasks against the board: every task must cite a requirement id a component on the newest draft cites. A task that cites any other id, or a board without a draft, fails the attempt as a semantic `traceability` failure, so the step's own retry can mend the plan before traceability checks it again.

Public surface:

- `CheckId CHECK = new CheckId("task-plan-guard")`: The id a pack's `required-checks` and a profile's rules name this guard by.
- `TaskPlanGuard(MemoryCodec codec)`
- `Set<CheckId> checks()`
- `TaskPlan verify(TaskPlan output)`: Always fails: the tasks can only be checked against the draft on the board.
- `TaskPlan verify(TaskPlan output, BoardView board)`: Checks every task against the ids the newest successful draft on `board` cites.

## Training

1. What is `TaskPlanGuard` responsible for?
2. Which methods does `TaskPlanGuard` expose?
3. What does the test `verifyWithoutABoardFails` cover?

### Answers

1. Checks the design-task-plan agent's tasks against the board: every task must cite a requirement id a component on the newest draft cites.
2. `checks`, `verify`.
3. `verifyWithoutABoardFails` in [factory-core/src/test/java/com/davidparry/factory/domain/design/TaskPlanGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/TaskPlanGuardTest.java) is the first test of `TaskPlanGuard`. It exercises the behavior named by that method: verify without a board fails. Other tests in that file: `aMissingComponentDraftFails`, `tasksThatCiteIdsOnEveryComponentPass`, `aTaskCitingAnIdNoComponentCitesFailsNamingTheIdsItMayCite`, `theNewestSuccessfulDraftIsTheOneTheTasksMustCite`.
