# GoldenCase

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/GoldenCase.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/GoldenCase.java).

## The type

One saved readiness case: requirements text with the status a verdict on it must have and the acceptance criteria it must cite. It does not call a model and it does not load files. The golden set is a test first; the running factory replays it as its canary, which `factory.canary.enabled` turns on everywhere but the local profile. A verdict satisfies a case when its status matches and its citations include the case's ids, either alone or followed by a colon and the criterion text. A verdict that cites more, or cites the right criteria for a wrong reason, still passes.

Public surface:

- `GoldenCase(String name, String requirements, ReadinessStatus status, List<String> requiredCitations)`
- `boolean satisfiedBy(ReadinessVerdict verdict)`: Whether `verdict` has this case's status and cites every required acceptance criterion.
- `GoldenCase renumbered(int offset)`: This case with each acceptance criterion id `AC-n`, in its requirements and in the citations it requires, moved to `AC-(n + offset)`: the same case, under ids a model has not seen with it, so a verdict has to cite what it read.

## Training

1. What is `GoldenCase` responsible for?
2. Which methods does `GoldenCase` expose?
3. What does the test `aCaseNeedsANameAndCitesNothingUnlessToldTo` cover?

### Answers

1. One saved readiness case: requirements text with the status a verdict on it must have and the acceptance criteria it must cite.
2. `satisfiedBy`, `renumbered`.
3. `aCaseNeedsANameAndCitesNothingUnlessToldTo` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/GoldenCaseTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/GoldenCaseTest.java) is the first test of `GoldenCase`. It exercises the behavior named by that method: a case needs a name and cites nothing unless told to. Other tests in that file: `onlyAVerdictWithTheCasesStatusAndEveryCitationSatisfiesIt`, `aCitedCriterionIdMayBeFollowedByItsTextButMustMatchTheWholeId`, `aRenumberedCaseMovesEveryCriterionIdItNamesAndKeepsItsStatus`, `aVariantMovesIdsUp`.
