# TraceabilityGuard

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/TraceabilityGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/TraceabilityGuard.java).

## The type

Checks the traceability agent's report against the board: it must cover every requirement id on the newest component draft and name no id that draft lacks, and every task in the newest task plan must cite an id on the draft. Any mismatch, or a board without a draft, fails the attempt as a semantic `traceability` failure.

Public surface:

- `CheckId CHECK = new CheckId("traceability-guard")`: The id a pack's `required-checks` and a profile's rules name this guard by.
- `TraceabilityGuard(MemoryCodec codec)`
- `Set<CheckId> checks()`
- `TraceabilityReport verify(TraceabilityReport output)`: Always fails: the report can only be checked against the board.
- `TraceabilityReport verify(TraceabilityReport output, BoardView board)`: Checks the report against the newest successful draft and task plan on `board`.

## Training

1. What is `TraceabilityGuard` responsible for?
2. Which methods does `TraceabilityGuard` expose?
3. What does the test `verifyWithoutABoardFails` cover?

### Answers

1. Checks the traceability agent's report against the board: it must cover every requirement id on the newest component draft and name no id that draft lacks, and every task in the newest task plan must cite an id on the draft.
2. `checks`, `verify`.
3. `verifyWithoutABoardFails` in [factory-core/src/test/java/com/davidparry/factory/domain/design/TraceabilityGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/TraceabilityGuardTest.java) is the first test of `TraceabilityGuard`. It exercises the behavior named by that method: verify without a board fails. Other tests in that file: `aMissingComponentDraftFails`, `aReportThatDropsADraftRequirementIdFails`, `aReportIdThatIsNotOnTheDraftFails`, `aTaskWhoseRequirementIdIsNotOnTheDraftFails`, `aMatchingReportPasses`, `onlyTheDesignAgentsSucceededAttemptsAreRead`.
