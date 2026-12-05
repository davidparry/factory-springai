# PropositionQuery

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/PropositionQuery.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/PropositionQuery.java).

## The type

A scoped read of long-term memory, after DICE's `PropositionQuery`. There is no query without a context: build one with `forContext(ContextId)`, then narrow it. Code that hands a query to a model builds the scope first and lets the model only narrow it.

Public surface:

- `PropositionQuery(ContextId contextId, Set<KnowledgeType> types, Set<PropositionStatus> statuses, int minLevel, int maxLevel, double minEffectiveConfidence, double minImportance, String text, Order orderBy, int limit)`
- `int DEFAULT_LIMIT = 20`
- `static PropositionQuery forContext(ContextId contextId)`: Active propositions of every type in the context, most confident first.
- `PropositionQuery withTypes(Set<KnowledgeType> types)`
- `PropositionQuery withStatuses(Set<PropositionStatus> statuses)`
- `PropositionQuery withLevels(int minLevel, int maxLevel)`
- `PropositionQuery withMinEffectiveConfidence(double minimum)`
- `PropositionQuery withMinImportance(double minimum)`
- `PropositionQuery withText(String text)`
- `PropositionQuery orderedBy(Order order)`
- `PropositionQuery withLimit(int limit)`
- `PropositionQuery narrowedBy(PropositionQuery narrower)`: This query further restricted by `narrower`: the context stays this one, types and statuses are intersected, floors and the limit take the stricter value.
- `boolean matches(Proposition proposition, Instant now)`
- `int hits(Proposition proposition)`: How many of the query's words the proposition contains.
- `List<Proposition> select(List<Proposition> propositions, Instant now)`: Matching propositions in this query's order, most text hits first, at most `limit()`.

Nested enum `PropositionQuery.Order`:

- `EFFECTIVE_CONFIDENCE`
- `IMPORTANCE`
- `RECENCY`

## Training

1. What is `PropositionQuery` responsible for?
2. Which methods does `PropositionQuery` expose?
3. What does the test `aQueryIsAlwaysScopedToAContextAndDefaultsToActivePropositionsOfEveryType` cover?

### Answers

1. A scoped read of long-term memory, after DICE's `PropositionQuery`.
2. `forContext`, `withTypes`, `withStatuses`, `withLevels`, `withMinEffectiveConfidence`, `withMinImportance`, `withText`, `orderedBy`, `withLimit`, `narrowedBy`, `matches`, `hits`, `select`.
3. `aQueryIsAlwaysScopedToAContextAndDefaultsToActivePropositionsOfEveryType` in [factory-core/src/test/java/com/davidparry/factory/domain/longterm/PropositionQueryTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/longterm/PropositionQueryTest.java) is the first test of `PropositionQuery`. It exercises the behavior named by that method: a query is always scoped to a context and defaults to active propositions of every type. Other tests in that file: `filtersApplyToTypeLevelImportanceTextAndConfidenceAfterFading`, `narrowingNeverWidensTheScope`, `emptySetsMeanTheDefaultsAndLevelsALimitAndABlankTextAreChecked`, `aSummaryAboveTheTopLevelIsLeftOutAndNarrowingToNoStatusMatchesNothing`, `theNewestRevisionComesFirstWhenOrderedByRecency`, `selectionRanksTextHitsFirstThenTheOrderThenTheId`.
