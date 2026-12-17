# EpisodeOutcome

Package `com.davidparry.factory.domain.episodic`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/episodic/EpisodeOutcome.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/episodic/EpisodeOutcome.java).

## The type

How a step's episode ended.

Public surface:

- `SUCCEEDED`: The step succeeded, and no person sent it back afterwards.
- `FAILED`: The run failed at the step.
- `ESCALATED`: The run was escalated to a person at the step.
- `TERMINATED`: The run was stopped at the step, by a limit or a guardrail.
- `UNRESOLVED`: The step did not succeed, and the run ended for another reason or at another step.
- `static EpisodeOutcome endedAt(RunStatus status)`: What the run's end says of the step it ended at.
- `String code()`: The lower-case name a prompt shows, such as `escalated`.

## Training

1. What is `EpisodeOutcome` responsible for?
2. Which methods does `EpisodeOutcome` expose?
3. Which project types use `EpisodeOutcome`?

### Answers

1. How a step's episode ended.
2. `endedAt`, `code`.
3. [Episode](Episode.md), [EpisodeRecorder](EpisodeRecorder.md), [EpisodeRepositoryContract](../../contract/EpisodeRepositoryContract.md), [JdbcEpisodeRepository](../../adapter/jdbc/JdbcEpisodeRepository.md), [MemoryDocuments](../../adapter/memory/MemoryDocuments.md), [ObsidianNotes](../../adapter/obsidian/ObsidianNotes.md), [RepresentativeSelector](RepresentativeSelector.md) and [UnreachableBackendContract](../../contract/UnreachableBackendContract.md).
