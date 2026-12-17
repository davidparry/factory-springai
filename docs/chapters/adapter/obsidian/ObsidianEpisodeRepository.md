# ObsidianEpisodeRepository

Package `com.davidparry.factory.adapter.obsidian`. Source: [backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianEpisodeRepository.java](../../../../backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianEpisodeRepository.java).

## The type

Episodes as notes in an Obsidian vault, one note per episode, named by its id, in a folder per agent under . A recording holds the vault's lock and writes a note only where there is none, so an episode recorded again, by whichever process, keeps its first note.

Public surface:

- `ObsidianEpisodeRepository(Path folder)`
- `boolean record(Episode episode)`
- `List<Episode> query(EpisodeQuery query)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. ObsidianEpisodeRepository uses `Logger` in this file.

## Training

1. What is `ObsidianEpisodeRepository` responsible for?
2. Which methods does `ObsidianEpisodeRepository` expose?
3. What does the test `aRecordedEpisodeIsANoteNamedByItsIdInItsAgentsFolder` cover?

### Answers

1. Episodes as notes in an Obsidian vault, one note per episode, named by its id, in a folder per agent under .
2. `record`, `query`.
3. `aRecordedEpisodeIsANoteNamedByItsIdInItsAgentsFolder` in [backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianEpisodeRepositoryTest.java](../../../../backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianEpisodeRepositoryTest.java) is the first test of `ObsidianEpisodeRepository`. It exercises the behavior named by that method: a recorded episode is a note named by its id in its agents folder. Other tests in that file: `anEditMadeInObsidianCountsFromTheNextQuery`, `notesThatMakeNoEpisodeOrAnotherThanTheirNameAreSkippedWithOneWarning`, `aNoteThatNoLongerMakesItsEpisodeStillKeepsItFromBeingRecordedAgain`, `aDeletedNoteIsForgottenAndFreesItsIdWhileOtherAgentsNotesStay`, `aNoteDeletedWhileItsFolderIsReadIsLeftOut`. [ObsidianEpisodeRepositoryIT](../../../../backends/factory-obsidian/src/integration/java/com/davidparry/factory/adapter/obsidian/ObsidianEpisodeRepositoryIT.java) also runs the 4 tests of [EpisodeRepositoryContract](../../contract/EpisodeRepositoryContract.md).
