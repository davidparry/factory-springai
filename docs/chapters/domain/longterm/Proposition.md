# Proposition

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/Proposition.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/Proposition.java).

## The type

One piece of long-term knowledge, after DICE's `Proposition`: a statement scoped to a `ContextId`, with how sure we are of it, how much it matters, and how fast it fades.

Public surface:

- `Proposition(UUID id, ContextId context, String subject, String text, KnowledgeType type, double confidence, double importance, double decay, int level, PropositionStatus status, boolean pinned, int reinforceCount, List<SourceRef> sources, String producer, Instant created, Instant revised, Instant lastAccessed)`
- `double DECAY_K = 2.0`: DICE's decay constant: effective confidence is `confidence * e^(-decay * K * days)`.
- `static Proposition stated(ContextId context, String subject, String text, KnowledgeType type, double confidence, double importance, double decay, boolean pinned, SourceRef source, String producer, Instant now)`: A new, unsaved proposition stated now.
- `double effectiveConfidence(Instant now)`: Confidence after fading since the last revision.
- `Proposition absorbEvidence(Proposition evidence, Instant now)`: The same statement made again counts as independent evidence: confidence combines as `1 - (1 - a)(1 - b)`, the sources are joined, and fading starts over.
- `Proposition withStatus(PropositionStatus status)`
- `Proposition withId(UUID id)`
- `Proposition withLevel(int level)`
- `Proposition withSources(List<SourceRef> sources)`
- `Proposition accessed(Instant now)`
- `boolean sameStatementAs(Proposition other)`: Whether two statements say the same thing, ignoring case and spacing.
- `String toString()`

## Training

1. What is `Proposition` responsible for?
2. Which methods does `Proposition` expose?
3. What does the test `effectiveConfidenceFadesFromTheLastRevisionAtDicesRate` cover?

### Answers

1. One piece of long-term knowledge, after DICE's `Proposition`: a statement scoped to a `ContextId`, with how sure we are of it, how much it matters, and how fast it fades.
2. `stated`, `effectiveConfidence`, `absorbEvidence`, `withStatus`, `withId`, `withLevel`, `withSources`, `accessed`, `sameStatementAs`, `toString`.
3. `effectiveConfidenceFadesFromTheLastRevisionAtDicesRate` in [factory-core/src/test/java/com/davidparry/factory/domain/longterm/PropositionTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/longterm/PropositionTest.java) is the first test of `Proposition`. It exercises the behavior named by that method: effective confidence fades from the last revision at dices rate. Other tests in that file: `aPinnedOrUndecayingPropositionDoesNotFade`, `absorbingTheSameStatementCombinesConfidenceJoinsSourcesAndRestartsFading`, `itsTextIsLeftOutOfToStringAndItsFieldsAreChecked`, `aSavedPropositionNamesItsIdInToString`, `aLevelOrACountOfReinforcementsBelowNothingIsRefusedAndNoSourcesAreNone`, `evidenceThatIsPinnedPinsWhatItReinforcesAndAPinnedOneStaysPinned`.
