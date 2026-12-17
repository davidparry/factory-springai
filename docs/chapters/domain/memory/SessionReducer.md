# SessionReducer

Package `com.davidparry.factory.domain.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/memory/SessionReducer.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/memory/SessionReducer.java).

## The type

Reduces an advisory slice to a `SessionProjection` without a model. The newest answer to a question settles it and replaces the older answers to it, a question asked with no answer stays open until an answer follows, and an earlier compactor's summary is kept as it is. Nothing is cut to make the projection shorter: every answer still current is in it, word for word, by sequence. The narrative names the replaced answers, within the token bound it is given.

Public surface:

- `int ALGORITHM = 1`: The version of this reduction, recorded in each projection it builds.
- `String NARRATIVE_HEADING = "Answers replaced by a newer answer to the same question:"`: How a narrative opens, before the replaced answers it names.
- `SessionReducer(TokenEstimator estimator, int narrativeTokens)`
- `Optional<SessionProjection> reduce(MemoryId slice, long watermark, List<MemoryEntry> entries)`: The projection of `entries`, the slice's visible entries at `watermark`, oldest first; empty when no answer was replaced, since a prompt would then show every entry anyway.

## Training

1. What is `SessionReducer` responsible for?
2. Which methods does `SessionReducer` expose?
3. What does the test `whenNoAnswerWasReplacedThereIsNothingToProject` cover?

### Answers

1. Reduces an advisory slice to a `SessionProjection` without a model.
2. `reduce`.
3. `whenNoAnswerWasReplacedThereIsNothingToProject` in [factory-core/src/test/java/com/davidparry/factory/domain/memory/SessionReducerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/memory/SessionReducerTest.java) is the first test of `SessionReducer`. It exercises the behavior named by that method: when no answer was replaced there is nothing to project. Other tests in that file: `theNewestAnswerToAQuestionSettlesItAndReplacesTheOlderOnes`, `aQuestionStaysOpenUntilAnAnswerFollowsIt`, `aQuestionAskedAgainKeepsTheAnswerItHad`, `anEarlierCompactorsSummaryIsKeptAsItIs`, `theNarrativeNamesWhatFitsItsBoundAndCountsTheRest`, `theDigestNamesWhatTheProjectionHoldsButNotTheHeadItCovers`, `anEntryOfAnotherSliceHiddenOrPastTheHeadIsRefused`.
