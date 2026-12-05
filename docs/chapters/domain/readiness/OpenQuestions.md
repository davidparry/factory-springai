# OpenQuestions

Package `com.davidparry.factory.domain.readiness`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/readiness/OpenQuestions.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/readiness/OpenQuestions.java).

## The type

What a run waiting for answers asks: its newest verdict's missing items that no earlier round asked, in the verdict's order, at most a round's limit. The earlier rounds are replayed the same way, so an item a round left out at the limit is asked when a later verdict lists it again, and an item a round asked is never asked again. Two items are the same whatever their case and spacing, and a blank item is no question.

Public surface:

- `static List<String> of(List<ReadinessVerdict> rounds, int perRound)`: The questions the newest of `rounds` asks.

## Training

1. What is `OpenQuestions` responsible for?
2. Which methods does `OpenQuestions` expose?
3. What does the test `aFirstRoundAsksItsMissingItemsInOrderUpToTheLimit` cover?

### Answers

1. What a run waiting for answers asks: its newest verdict's missing items that no earlier round asked, in the verdict's order, at most a round's limit.
2. `of`.
3. `aFirstRoundAsksItsMissingItemsInOrderUpToTheLimit` in [factory-core/src/test/java/com/davidparry/factory/domain/readiness/OpenQuestionsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/readiness/OpenQuestionsTest.java) is the first test of `OpenQuestions`. It exercises the behavior named by that method: a first round asks its missing items in order up to the limit. Other tests in that file: `anItemAnEarlierRoundAskedIsNotAskedAgainWhateverItsCaseAndSpacing`, `anItemARoundLeftOutAtTheLimitIsAskedWhenALaterVerdictListsItAgain`, `aRoundAsksEachItemOnceAndNoBlankOne`, `noRoundsAndAVerdictWithNothingMissingAskNothing`, `aRoundAsksAtLeastOneQuestion`.
