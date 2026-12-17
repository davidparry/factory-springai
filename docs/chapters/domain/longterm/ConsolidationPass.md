# ConsolidationPass

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/ConsolidationPass.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/ConsolidationPass.java).

## The type

After a run's proposals are admitted, joins a context's active level-0 propositions of one type into one level-1 summary once at least `consolidateAfter` of them are active. The summary supersedes that type's previous one on every pass, and the propositions it joins stay active. Deterministic: the texts are joined, never rewritten by a model. `TopicViewBuilder` takes its place when `factory.memory.v2.knowledge.enabled` is set.

Public surface:

- `ConsolidationPass(PropositionRepository repository, LongTermSettings settings)`
- `void consolidate(ContextId context, Instant now)`

## Training

1. What is `ConsolidationPass` responsible for?
2. Which methods does `ConsolidationPass` expose?
3. What does the test `fewerThanTheThresholdAreLeftAlone` cover?

### Answers

1. After a run's proposals are admitted, joins a context's active level-0 propositions of one type into one level-1 summary once at least `consolidateAfter` of them are active.
2. `consolidate`.
3. `fewerThanTheThresholdAreLeftAlone` in [factory-core/src/test/java/com/davidparry/factory/domain/longterm/ConsolidationPassTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/longterm/ConsolidationPassTest.java) is the first test of `ConsolidationPass`. It exercises the behavior named by that method: fewer than the threshold are left alone. Other tests in that file: `threeStatementsOfOneTypeBecomeALevelOneSummaryAndALaterPassSupersedesIt`.
