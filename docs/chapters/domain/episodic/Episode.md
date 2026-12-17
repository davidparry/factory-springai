# Episode

Package `com.davidparry.factory.domain.episodic`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/episodic/Episode.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/episodic/Episode.java).

## The type

What one step of a finished run did and how it ended, kept so that a later step like it may learn from it. Its `id()` is the digest of where it came from, so recording it again adds nothing.

Public surface:

- `Episode(MemoryScope scope, AgentId agent, int contractVersion, WorkId work, StepKey step, int firstAttempt, int lastAttempt, EpisodeOutcome outcome, String failureClass, List<Long> evidence, String summary, String lesson, List<ContextId> contexts, Instant endedAt)`
- `int SUMMARY_LIMIT = 400`
- `int LESSON_LIMIT = 400`
- `int FAILURE_CLASS_LIMIT = 200`
- `Comparator<Episode> NEWEST_FIRST`: The order a query returns: the newest first, then by id among episodes that ended together.
- `String id()`: The SHA-256 of where it came from: its work, step, attempt range, agent and contract version.

## Training

1. What is `Episode` responsible for?
2. Which methods does `Episode` expose?
3. What does the test `anEpisodesIdIsTheDigestOfItsWorkStepAttemptsAgentAndContract` cover?

### Answers

1. What one step of a finished run did and how it ended, kept so that a later step like it may learn from it.
2. `id`.
3. `anEpisodesIdIsTheDigestOfItsWorkStepAttemptsAgentAndContract` in [factory-core/src/test/java/com/davidparry/factory/domain/episodic/EpisodeTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/episodic/EpisodeTest.java): Two recordings of one step's attempts under one contract are the same episode, whatever they say. Other tests in that file: `itsTextIsStrippedAndCutToItsLimitBlankTextIsNoneAndItsEvidenceAscends`, `anEpisodeNeedsAContractAnUpwardAttemptRangeBoardSequencesAndASummary`, `anEpisodeNeedsItsScopeAgentWorkStepOutcomeEvidenceAndEnd`, `theNewestEpisodeComesFirstAndEpisodesThatEndedTogetherGoById`, `aQueryMatchesItsTenantFactoryProjectAgentAndContractWhateverRepositoryARunRead`, `aQueryNeedsItsPartitionAndReadsAtLeastOneEpisode`, `theRunsEndSaysHowTheStepItEndedAtEnded`.
