# DesignGuard

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/DesignGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/DesignGuard.java).

## The type

Checks that the design-components agent's draft covers the requirements: it needs a component, every component must cite a requirement id, and when the board holds requirements every cited id has to appear in that text and every acceptance criterion that text defines, as `RequirementIds.covered` reads it, has to be cited by some component. The later design guards check their answers against this draft, so a criterion it covers stays traced through every later output. A draft that breaks a rule fails the attempt as a semantic `schema-invalid` failure. Whether a component does what the criterion it cites asks is not checked.

Public surface:

- `CheckId CHECK = new CheckId("design-guard")`: The id a pack's `required-checks` and a profile's rules name this guard by.
- `Set<CheckId> checks()`
- `ComponentDraft verify(ComponentDraft output)`: Checks the draft alone: its cited ids are not compared with any requirements.
- `ComponentDraft verify(ComponentDraft output, BoardView board)`: Checks the draft, comparing its cited ids with the newest requirements on `board`.

## Training

1. What is `DesignGuard` responsible for?
2. Which methods does `DesignGuard` expose?
3. What does the test `aDraftNeedsAComponentAndEachComponentCitesARequirement` cover?

### Answers

1. Checks that the design-components agent's draft covers the requirements: it needs a component, every component must cite a requirement id, and when the board holds requirements every cited id has to appear in that text and every acceptance criterion that text defines, as `RequirementIds.covered` reads it, has to be cited by some component.
2. `checks`, `verify`.
3. `aDraftNeedsAComponentAndEachComponentCitesARequirement` in [factory-core/src/test/java/com/davidparry/factory/domain/design/DesignGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/DesignGuardTest.java) is the first test of `DesignGuard`. It exercises the behavior named by that method: a draft needs a component and each component cites a requirement. Other tests in that file: `withoutRequirementsOnTheBoardAnyCitationPasses`, `aDraftCheckedAloneIsNotComparedWithAnyRequirements`, `everyCitedIdMustAppearInTheRequirements`, `aCatalogThatPostsAc1LetsADesignDraftCiteIt`, `everyCriterionTheBoardDefinesIsCitedBySomeComponent`, `eachAlternativeNeedsAnIdOfItsOwnAndIsCheckedAsADraft`.
