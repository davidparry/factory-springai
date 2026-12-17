# ReadinessGuard

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/ReadinessGuard.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/ReadinessGuard.java).

## The type

Rules the judge cannot override from the prompt. When the requirements, the answers, and the client id's mapped projects name no public https repository, the first missing item is `REPOSITORY_MISSING` and READY becomes NEEDS_CLARIFICATION, `ReasonCode.REPOSITORY_REQUIRED`. When one of them does name a repository, a verdict that asks for a repository URL anyway loses that question, `ReasonCode.REPOSITORY_KNOWN`, and becomes READY when it had nothing else to ask. A READY verdict also becomes NEEDS_CLARIFICATION when it cites no acceptance criterion, `ReasonCode.READY_WITHOUT_CITATION`, or when the newest requirements on the board hold criteria that contradict each other in a form `CriteriaConflicts` reads, `ReasonCode.CONTRADICTORY_CRITERIA`. A question about how to build the request, such as an endpoint or a status code, is taken out, `ReasonCode.DESIGN_DEFERRED`. When that was all the verdict still asked, and the business behavior is already stated, the verdict is READY so the catalog writes those requirements. A request for a different product is left as a question. The downgraded verdict lists what it is missing. A READY verdict that cites any criterion keeps its status: the guard checks that the list is not empty, not that a cited criterion is in the requirements or supports READY.

Public surface:

- `CheckId CHECK = new CheckId("readiness-guard")`: The id a pack's `required-checks` and a profile's rules name this guard by.
- `String REPOSITORY_MISSING = "the public https repository URL or URLs to check out"`: The question a round asks before any other when no repository URL is on the board.
- `ReadinessGuard()`: A guard that does not consult a client server.
- `ReadinessGuard(ProjectCatalog projects)`: `projects` are the URLs `repositories_for_client` returned for the work's client id.
- `Set<CheckId> checks()`
- `ReadinessVerdict verify(ReadinessVerdict output)`: The citation rule alone, for a caller without a board.
- `ReadinessVerdict verify(ReadinessVerdict output, BoardView board)`
- `Checked<ReadinessVerdict> check(ReadinessVerdict output, BoardView board)`

## Training

1. What is `ReadinessGuard` responsible for?
2. Which methods does `ReadinessGuard` expose?
3. What does the test `readyWithACitationPassesThrough` cover?

### Answers

1. Rules the judge cannot override from the prompt.
2. `checks`, `verify`, `check`.
3. `readyWithACitationPassesThrough` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/ReadinessGuardTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/ReadinessGuardTest.java) is the first test of `ReadinessGuard`. It exercises the behavior named by that method: ready with a citation passes through. Other tests in that file: `readyWithoutACitationIsDowngraded`, `needsClarificationIsLeftAlone`, `aVerdictWithoutAStatusIsLeftForThePolicy`, `theCitationRuleIsNamedWhenItDowngrades`, `readyWithoutARepositoryAsksForOneFirst`, `aClarificationWithoutARepositoryKeepsItsBusinessQuestion`, `aClarificationThatAlreadyAsksForTheRepositoryIsUnchanged`, `aMappedProjectSatisfiesTheRepositoryQuestion`, `aMappedProjectTakesTheJudgesRepositoryQuestionOutAndLeavesItReady`, `aMappedProjectLeavesTheOtherQuestionsOfARoundStanding`, `aRepositoryOnTheBoardTakesTheJudgesRepositoryQuestionOut`, `aMappedProjectCarriesAReadyVerdictOnABoardWithoutRequirements`, `aQuestionAboutARepositoryThatIsNotItsUrlStands`, `anApiUrlInTheStoryDoesNotSatisfyTheRepositoryQuestion`, `aRepositoryNamedInAnAnswerIsEnough`, `aVerdictWithoutAStatusOnABoardIsLeftForThePolicy`, `readyOnContradictoryCriteriaIsDowngradedWithTheQuestion`, `readyOnCriteriaThatHoldTogetherIsKept`, `onlyTheNewestRequirementsAreRead`, `designQuestionsAreDroppedAndAStatedBehaviorBecomesReady`, `aRequestForADifferentProductStaysAQuestion`, `aBusinessQuestionStaysWhenADesignQuestionIsDropped`, `aReadyVerdictThatAlsoListedADesignQuestionDropsOnlyThatQuestion`, `designQuestionsWithNoRequirementsStayUncited`, `designQuestionsAloneCiteTheRequirementsAndBecomeReady`, `aBoardWithoutRequirementsAsksForARepository`.
