# RepresentativeSelector

Package `com.davidparry.factory.domain.episodic`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/episodic/RepresentativeSelector.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/episodic/RepresentativeSelector.java).

## The type

Picks the episodes a prompt is shown from a partition's newest. The newest k are often k of the same thing; this shows as many different situations as the limit holds, a situation being an outcome with the failure behind it. Among episodes of situations not shown yet, the one that costs the fewest tokens goes first, so the tokens spent cover the most situations.

Public surface:

- `List<Episode> select(List<Episode> newestFirst, int limit, ToIntFunction<Episode> tokens)`

## Training

1. What is `RepresentativeSelector` responsible for?
2. Which methods does `RepresentativeSelector` expose?
3. What does the test `theSelectionShowsMoreSituationsThanTheNewestWould` cover?

### Answers

1. Picks the episodes a prompt is shown from a partition's newest.
2. `select`.
3. `theSelectionShowsMoreSituationsThanTheNewestWould` in [factory-core/src/test/java/com/davidparry/factory/domain/episodic/RepresentativeSelectorTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/episodic/RepresentativeSelectorTest.java): The newest three are one situation three times; the selection shows three: the rarest failure, the success against a failing trend, and the newest of the common failure. Other tests in that file: `withRoomForTwoTheRarestFailureAndTheSuccessAgainstTheTrendTakeBoth`, `aSuccessIsKeptBackOnlyWhenFailuresOutnumberSuccesses`, `amongSituationsNotShownTheCheapestGoesFirstAndATieGoesToTheNewer`, `aPoolOfOneSituationGetsTheNewestAsATopKWould`, `aPoolTheLimitHoldsIsShownWhole`, `aSelectionHoldsAtLeastOneEpisodeAndKnowsWhatEachCosts`, `aSituationIsAnOutcomeWithTheFailureBehindIt`.
