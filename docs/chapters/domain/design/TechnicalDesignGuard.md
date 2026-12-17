# TechnicalDesignGuard

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/TechnicalDesignGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/TechnicalDesignGuard.java).

## The type

Checks the technical design. It needs a design and at least one requirement, and every requirement needs a title, a story, and a given, a when and a then. Against the board, every change must cite a requirement id the newest component draft cites, and an open choice the survey already settled is refused. A design that breaks a rule fails the attempt as `schema-invalid`.

Public surface:

- `CheckId CHECK = new CheckId("technical-design-guard")`: The id a pack's `required-checks` and a profile's rules name this guard by.
- `TechnicalDesignGuard(MemoryCodec codec)`
- `Set<CheckId> checks()`
- `TechnicalDesign verify(TechnicalDesign output)`
- `TechnicalDesign verify(TechnicalDesign output, BoardView board)`: Checks citations against the draft, and open choices against the survey, when the board has them.

## Training

1. What is `TechnicalDesignGuard` responsible for?
2. Which methods does `TechnicalDesignGuard` expose?
3. What does the test `aDesignThatCitesTheDraftAndLeavesAnUnsettledChoicePasses` cover?

### Answers

1. Checks the technical design.
2. `checks`, `verify`.
3. `aDesignThatCitesTheDraftAndLeavesAnUnsettledChoicePasses` in [factory-core/src/test/java/com/davidparry/factory/domain/design/TechnicalDesignGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/TechnicalDesignGuardTest.java) is the first test of `TechnicalDesignGuard`. It exercises the behavior named by that method: a design that cites the draft and leaves an unsettled choice passes. Other tests in that file: `aCitationOutsideTheDraftFailsTheTry`, `anEmptyChangeListFails`, `aChoiceTheSurveyAlreadySettledIsRefused`, `aBlankRequirementAndAMissingDraftFail`, `aLanguageTheSurveyNamesIsNotLeftOpen`.
