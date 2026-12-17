# EpisodeCandidates

Package `com.davidparry.factory.domain.episodic`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/episodic/EpisodeCandidates.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/episodic/EpisodeCandidates.java).

## The type

Offers an agent whose pack reads episodes what earlier steps like its own did: the episodes the `RepresentativeSelector` picks, up to the pack's limit, from the newest `POOL` of the agent's partition, leaving out the work's own, which its board already holds. Each is advice under the `episodes` heading, written under the contract version it names, and the offer is staged when the block is.

Public surface:

- `String SECTION = "episodes"`
- `String PREFIX = "h"`: Its candidates' ids start with this, which no board entry's or fact's does.
- `EpisodeCandidates(EpisodeRepository episodes, MemoryScope scope, RepresentativeSelector selector)`
- `CandidateOffer offer(MemoryQuery query)`

## Training

1. What is `EpisodeCandidates` responsible for?
2. Which methods does `EpisodeCandidates` expose?
3. What does the test `theSelectedEpisodesOfTheAgentsPartitionAreOfferedAsAdviceWithoutTheWorksOwn` cover?

### Answers

1. Offers an agent whose pack reads episodes what earlier steps like its own did: the episodes the `RepresentativeSelector` picks, up to the pack's limit, from the newest `POOL` of the agent's partition, leaving out the work's own, which its board already holds.
2. `offer`.
3. `theSelectedEpisodesOfTheAgentsPartitionAreOfferedAsAdviceWithoutTheWorksOwn` in [factory-core/src/test/java/com/davidparry/factory/domain/episodic/EpisodeCandidatesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/episodic/EpisodeCandidatesTest.java): The work's own episode is on its board already, and an episode written under another contract version is not the agent's; of the rest the selector picks the limit, a failing trend and the success against it. Other tests in that file: `anAgentWhosePackReadsNoEpisodesIsOfferedNone`, `anEpisodeCostsWhatItsTextCostsThePrompt`, `aStagedBlocksEpisodesAreOfferedAsStaged`, `anEpisodeShowsItsStepHowItEndedWhatItDidAndItsLesson`, `candidatesNeedTheirRepositoryScopeAndSelector`.
