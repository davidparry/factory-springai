# CatalogGuard

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/CatalogGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/CatalogGuard.java).

## The type

Checks the catalog agent's reply before anything of it is written. The guard does not read the spec server's findings or its verdict on the ask, and nothing here compares the criteria with the person's request, so a behavior the reply leaves out is not a failure. The catalog runs only on a story readiness found READY, so a draft needs a criterion, or an overlap when every behavior of the request is already in the catalog. Every criterion needs text and at least one scenario, read as `SpecDocument.drafted` splits it, and each scenario has to name a given, a when and a then, as the spec server requires. No scenario may be stated twice in the reply, whatever its case, spacing or punctuation. Each criterion is posted under the id `CatalogDraft.ids()` gives it, and no two may share one. Against the board, a criterion that names an id the requirements already define refines that criterion. A criterion that names none is numbered by its position, and that number must not be one the requirements already define for other text. A scenario that a requirement the catalog held when the step began already states is a duplicate, which the reply reports as an overlap instead. An overlap names a requirement that was in the catalog when the step began, and is given that requirement's title and file; one that names another is refused with the first ten ids the catalog held, or with the word that it held none, so the person who reads the refusal sees whether anything was there to repeat. An overlap that names the person's request itself, by its whole text or by one of its lines, is left out when the criteria state each scenario it names: the request is what the step writes, not a requirement it repeats. One that names no scenario, or one no criterion states, is refused, so no behavior of the request is dropped unwritten. A draft that breaks a rule fails the attempt as `schema-invalid`.

Public surface:

- `CheckId CHECK = new CheckId("catalog-guard")`: The id a pack's `required-checks` and a profile's rules name this guard by.
- `CatalogGuard()`: A guard for a catalog that held nothing when the step began, so it takes no overlap.
- `CatalogGuard(Function<BoardView, List<SpecDocument.Entry>> existing)`: `existing` gives the requirements the catalog held when the step began on a board.
- `Set<CheckId> checks()`
- `CatalogDraft verify(CatalogDraft output)`: Checks the draft alone: its ids are not compared with the requirements or the catalog.
- `CatalogDraft verify(CatalogDraft output, BoardView board)`: Checks the draft, then each numbered criterion's id against the newest requirements on `board`, and each scenario and overlap against the catalog as it was when the step began.

## Training

1. What is `CatalogGuard` responsible for?
2. Which methods does `CatalogGuard` expose?
3. What does the test `aReadyStoryNeedsACriterionAndEveryCriterionNeedsText` cover?

### Answers

1. Checks the catalog agent's reply before anything of it is written.
2. `checks`, `verify`.
3. `aReadyStoryNeedsACriterionAndEveryCriterionNeedsText` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/CatalogGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/CatalogGuardTest.java) is the first test of `CatalogGuard`. It exercises the behavior named by that method: a ready story needs a criterion and every criterion needs text. Other tests in that file: `twoCriteriaPostedUnderOneIdAreRefusedEvenWhenThePositionGaveIt`, `eachScenarioOfACriterionNamesAGivenAWhenAndAThen`, `aScenarioIsStatedOnceInTheReplyWhateverItsCaseOrPunctuation`, `aCriterionThatNamesAnIdTheBoardDefinesRefinesThatCriterion`, `aNumberedCriterionMayRepeatTheBoardsTextButNotTakeItsIdForOtherText`, `aBoardWithoutRequirementsLeavesNothingToCollideWith`, `aScenarioTheCatalogAlreadyHeldIsAnOverlapAndNotACriterion`, `anOverlapNamesTheRequirementItCollidesWithHowAndWhatTheRequestSays`, `anOverlapIsGivenTheTitleAndFileOfARequirementThatWasThereWhenTheStepBegan`, `anOverlapWithARequirementTheCatalogLacksIsToldTheFirstTenItHeld`, `anOverlapThatNamesTheRequestItselfIsLeftOutWhenTheCriteriaStateEachOfItsScenarios`, `anOverlapThatNamesTheRequestItselfIsRefusedUnlessTheCriteriaStateEachOfItsScenarios`.
