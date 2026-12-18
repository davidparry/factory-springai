# TestSetupGuard

Package `com.davidparry.factory.domain.testing`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/testing/TestSetupGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/testing/TestSetupGuard.java).

## The type

Checks the setup plan against the newest project facts: every choice names a testable unit and a recipe `project_inspect` offered it, chosen once; a glue package is a Java package under the unit's base package; and every testable unit with a gap gets a recipe. A plan that breaks a rule fails the attempt as `schema-invalid`.

Public surface:

- `CheckId CHECK = new CheckId("test-setup-guard")`: The id a pack's `required-checks` and a profile's rules name this guard by.
- `Set<CheckId> checks()`
- `TestSetupPlan verify(TestSetupPlan output)`
- `TestSetupPlan verify(TestSetupPlan output, BoardView board)`

## Training

1. What is `TestSetupGuard` responsible for?
2. Which methods does `TestSetupGuard` expose?
3. What does the test `aPlanThatClosesEveryGapWithAnOfferedRecipePasses` cover?

### Answers

1. Checks the setup plan against the newest project facts: every choice names a testable unit and a recipe `project_inspect` offered it, chosen once; a glue package is a Java package under the unit's base package; and every testable unit with a gap gets a recipe.
2. `checks`, `verify`.
3. `aPlanThatClosesEveryGapWithAnOfferedRecipePasses` in [factory-core/src/test/java/com/davidparry/factory/domain/testing/TestSetupGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/testing/TestSetupGuardTest.java) is the first test of `TestSetupGuard`. It exercises the behavior named by that method: a plan that closes every gap with an offered recipe passes. Other tests in that file: `aGluePackageMayBeTheBasePackageOrUnderItAndAnyPackageWhenThereIsNoBase`, `theShapeOfEachChoiceIsCheckedWithoutTheBoard`, `aChoiceMustNameATestableUnitAndARecipeItWasOffered`, `aGlueOutsideTheBasePackageOrAGapLeftOpenFails`.
