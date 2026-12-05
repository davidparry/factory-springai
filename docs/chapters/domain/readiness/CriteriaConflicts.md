# CriteriaConflicts

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/CriteriaConflicts.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/CriteriaConflicts.java).

## The type

Finds acceptance criteria that contradict each other in a form code can read, so a READY verdict on them is not kept whatever the judge says. Three forms count, between two `AC-n:` criteria:

Package-private and protected members:

- `static Optional<Conflict> first(String requirements)`: The first two criteria, in the order they are written, that contradict each other.

## Training

1. What is `CriteriaConflicts` responsible for?
2. Which package-private or protected methods does `CriteriaConflicts` declare?
3. What does the test `aCriterionThatSaysItIsContraryToAnotherContradictsIt` cover?

### Answers

1. Finds acceptance criteria that contradict each other in a form code can read, so a READY verdict on them is not kept whatever the judge says.
2. `first`.
3. `aCriterionThatSaysItIsContraryToAnotherContradictsIt` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/CriteriaConflictsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/CriteriaConflictsTest.java) is the first test of `CriteriaConflicts`. It exercises the behavior named by that method: a criterion that says it is contrary to another contradicts it. Other tests in that file: `contraryToACriterionTheTextDoesNotHoldIsNoConflict`, `theSameStatementWithAndWithoutANegationContradictsItself`, `twoNegationsCancelOut`, `aStatementThatIsOnlyANegationContradictsNothing`, `negationsOfQuantitiesThatDifferAreDifferentStatements`, `theSameStatementWithOneQuantityChangedContradictsItself`, `oneQuantitySpeltTwoWaysIsTheSameQuantity`, `quantitiesInDifferentUnitsAreLeftToTheJudge`, `criteriaThatDifferInTwoQuantitiesAreExamples`, `numbersWithoutAUnitArePartOfTheStatement`, `theSameCriterionTwiceIsNoConflict`, `criteriaOnOneLineAreReadOneByOne`, `aCriterionEndsWithItsParagraph`, `theFirstConflictInWritingOrderIsReported`, `storiesTheJudgeFindsReadyHoldNoConflict`.
