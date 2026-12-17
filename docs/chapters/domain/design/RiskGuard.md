# RiskGuard

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/RiskGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/RiskGuard.java).

## The type

Checks the design-risks agent's list: no risk is blank, and none is listed twice, whatever its letter case or spacing. Against the board, every risk names an id a later step can trace it to, as a whole word in any letter case: a component of the newest component draft, a requirement that draft cites, or a requirement the newest requirements define. A board that holds none of those leaves nothing to name. A list that breaks a rule fails the attempt as `schema-invalid`.

Public surface:

- `CheckId CHECK = new CheckId("risk-guard")`: The id a pack's `required-checks` and a profile's rules name this guard by.
- `RiskGuard(MemoryCodec codec)`
- `Set<CheckId> checks()`
- `RiskList verify(RiskList output)`: Checks the list alone: no risk is compared with the board's ids.
- `RiskList verify(RiskList output, BoardView board)`: Checks the list, then that each risk names a component or requirement id on `board`.

## Training

1. What is `RiskGuard` responsible for?
2. Which methods does `RiskGuard` expose?
3. What does the test `aBlankRiskOrOneListedTwiceIsRefused` cover?

### Answers

1. Checks the design-risks agent's list: no risk is blank, and none is listed twice, whatever its letter case or spacing.
2. `checks`, `verify`.
3. `aBlankRiskOrOneListedTwiceIsRefused` in [factory-core/src/test/java/com/davidparry/factory/domain/design/RiskGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/RiskGuardTest.java) is the first test of `RiskGuard`. It exercises the behavior named by that method: a blank risk or one listed twice is refused. Other tests in that file: `everyRiskNamesAComponentOrARequirementTheBoardHolds`, `requirementsAloneAreEnoughToName`, `aBoardWithNoIdLeavesNothingToNameButABlankCitationIsNotOne`.
