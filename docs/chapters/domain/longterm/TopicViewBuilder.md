# TopicViewBuilder

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/TopicViewBuilder.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/TopicViewBuilder.java).

## The type

After a run's proposals are admitted, gives each type with at least `consolidateAfter` active level-0 propositions one level-1 topic view under `summary:<type>`. The view names its members by subject instead of repeating them, so it never says again what a prompt shows beside it: the contested subjects first, so a conflict stays in view, then the active ones, as many as fit the token budget, then how many it leaves out. Its first line carries a digest of the members' ids, statuses, revisions and validity. While that is unchanged nothing is written; otherwise the new view supersedes the old one, which stops holding.

Public surface:

- `TopicViewBuilder(PropositionRepository repository, LongTermSettings settings, ToIntFunction<String> tokens, int tokenBudget)`
- `void consolidate(ContextId context, Instant now)`

## Training

1. What is `TopicViewBuilder` responsible for?
2. Which methods does `TopicViewBuilder` expose?
3. What does the test `theViewNamesItsFactsWithoutRepeatingThemAndAnUnchangedContextKeepsIt` cover?

### Answers

1. After a run's proposals are admitted, gives each type with at least `consolidateAfter` active level-0 propositions one level-1 topic view under `summary:<type>`.
2. `consolidate`.
3. `theViewNamesItsFactsWithoutRepeatingThemAndAnUnchangedContextKeepsIt` in [factory-core/src/test/java/com/davidparry/factory/domain/longterm/TopicViewBuilderTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/longterm/TopicViewBuilderTest.java): The summary used to repeat every fact and to be written again on each pass, changed or not. Other tests in that file: `fewerThanTheThresholdAreLeftAlone`, `aChangedFactRewritesTheViewAndTheOldViewStopsHolding`, `contestedSubjectsAreNamedFirstAndALegacySummaryGivesWayToTheView`, `aViewKeepsWithinItsBudgetAndSaysHowManyFactsItLeavesOut`, `aHeaderOverTheBudgetIsStillWrittenWithTheCountOfWhatItLeavesOut`, `aBudgetOfNoTokensIsRefused`.
