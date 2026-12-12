# ArchitectureSurveys

Package `com.davidparry.factory.adapter.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/readiness/ArchitectureSurveys.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/readiness/ArchitectureSurveys.java).

## The type

Builds the architecture index from checkouts already on disk, reuses a stored picture when the source fingerprint still matches, and stores the narrative the survey model writes. An area is read one at a time, and only an area whose files changed is written again.

Public surface:

- `ArchitectureSurveys(ArchitectureMemory memory)`
- `Optional<ArchitectureBrief> surveyed(String clientId, List<Found> repositories, Path sandbox, String session)`: The stored picture when every checkout's source fingerprint still matches.
- `Optional<String> input(List<Found> repositories, Path sandbox, String session)`: The index the survey model reads.
- `ArchitectureBrief accept(BoardView board, String clientId, List<Found> repositories, Path sandbox, String session, String narrative)`: Pins `narrative` for each checkout and returns the picture later steps are shown.
- `String area(BoardView board, Path checkout, String url, String areaId)`: The stored brief of `areaId` when its files are unchanged.

## Training

1. What is `ArchitectureSurveys` responsible for?
2. Which methods does `ArchitectureSurveys` expose?
3. What does the test `nothingCheckedOutStoresTheNarrativeAndSkipsTheModelInput` cover?

### Answers

1. Builds the architecture index from checkouts already on disk, reuses a stored picture when the source fingerprint still matches, and stores the narrative the survey model writes.
2. `surveyed`, `input`, `accept`, `area`.
3. `nothingCheckedOutStoresTheNarrativeAndSkipsTheModelInput` in [factory-core/src/test/java/com/davidparry/factory/adapter/readiness/ArchitectureSurveysTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/readiness/ArchitectureSurveysTest.java) is the first test of `ArchitectureSurveys`. It exercises the behavior named by that method: nothing checked out stores the narrative and skips the model input. Other tests in that file: `aMatchingFingerprintIsReusedAndAChangedCheckoutIsNot`, `aSecondRepositoryIsSeparatedAndALongIndexIsCut`, `aReadmeIsLeftOutOnceTheIndexHasFilledItsLimit`.
