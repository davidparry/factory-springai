# TechnicalDesignGuard

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/TechnicalDesignGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/TechnicalDesignGuard.java).

## The type

What makes a technical design usable: it copies the application survey, every change cites a requirement id the component draft cites and has a Given/When/Then scenario for that id, and an open choice is not one the survey already settled.

Public surface:

- `static Optional<String> problem(TechnicalDesign design, ComponentDraft draft, ApplicationSurvey survey)`: Why `design` does not fit `survey` and `draft`, or empty when it does.

## Training

1. What is `TechnicalDesignGuard` responsible for?
2. Which methods does `TechnicalDesignGuard` expose?
3. What does the test `aDesignThatCopiesTheSurveyAndCitesTheDraftFits` cover?

### Answers

1. What makes a technical design usable: it copies the application survey, every change cites a requirement id the component draft cites and has a Given/When/Then scenario for that id, and an open choice is not one the survey already settled.
2. `problem`.
3. `aDesignThatCopiesTheSurveyAndCitesTheDraftFits` in [factory-core/src/test/java/com/davidparry/factory/domain/design/TechnicalDesignGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/TechnicalDesignGuardTest.java) is the first test of `TechnicalDesignGuard`. It exercises the behavior named by that method: a design that copies the survey and cites the draft fits. Other tests in that file: `aCitationOutsideTheDraftIsRefused`, `anOptionTheSurveyAlreadySettledIsRefusedAndOneItDoesNotMentionStands`, `aChangeWithoutAScenarioIsRefused`, `aScenarioThatCitesAnUnknownIdOrOmitsAClauseIsRefused`, `aMissingSurveyOrDraftIsItsOwnProblem`.
