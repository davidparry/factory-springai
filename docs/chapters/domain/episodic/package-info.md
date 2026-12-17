# package-info

Package `com.davidparry.factory.domain.episodic`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/episodic/package-info.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/episodic/package-info.java).

## The type

What each step of a finished run did and how it ended. The `EpisodeRecorder` writes an `Episode` for every step from the run's memory job, off the pass, into an `EpisodeRepository` that keeps them apart by tenant, factory, project, agent and contract version. `EpisodeCandidates` offers an agent whose pack reads episodes the earlier ones the `RepresentativeSelector` picks: as many different outcomes as the limit holds, not only the newest.

Types in this package:

- [Episode](Episode.md)
- [EpisodeCandidates](EpisodeCandidates.md)
- [EpisodeOutcome](EpisodeOutcome.md)
- [EpisodeQuery](EpisodeQuery.md)
- [EpisodeRecorder](EpisodeRecorder.md)
- [EpisodeRepository](EpisodeRepository.md)
- [RepresentativeSelector](RepresentativeSelector.md)

## Training

1. What is the package `com.davidparry.factory.domain.episodic` for?
2. Which types does it hold?

### Answers

1. What each step of a finished run did and how it ended.
2. `Episode`, `EpisodeCandidates`, `EpisodeOutcome`, `EpisodeQuery`, `EpisodeRecorder`, `EpisodeRepository`, `RepresentativeSelector`.
