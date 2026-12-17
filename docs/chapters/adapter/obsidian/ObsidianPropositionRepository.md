# ObsidianPropositionRepository

Package `com.davidparry.factory.adapter.obsidian`. Source: [backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianPropositionRepository.java](../../../../backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianPropositionRepository.java).

## The type

Propositions as notes in an Obsidian vault, one note per proposition in a folder per context. Ids are random GUIDs, and a new note is named by its id. Writes hold the vault's lock, and a save checks the context's notes on disk while holding it, so a context never gains two active propositions about one subject, whichever process writes.

Public surface:

- `ObsidianPropositionRepository(Path folder)`
- `Proposition save(Proposition proposition)`
- `Optional<Proposition> findById(UUID id)`
- `List<Proposition> query(PropositionQuery query, Instant now)`
- `List<Proposition> findBySubject(ContextId context, String subject)`
- `void touchAccessed(Collection<UUID> ids, Instant now)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. ObsidianPropositionRepository uses `Logger` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. ObsidianPropositionRepository uses `JsonNode` in this file.

## Training

1. What is `ObsidianPropositionRepository` responsible for?
2. Which methods does `ObsidianPropositionRepository` expose?
3. What does the test `aSavedPropositionIsANoteNamedByItsIdInItsContextsFolder` cover?

### Answers

1. Propositions as notes in an Obsidian vault, one note per proposition in a folder per context.
2. `save`, `findById`, `query`, `findBySubject`, `touchAccessed`.
3. `aSavedPropositionIsANoteNamedByItsIdInItsContextsFolder` in [backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianPropositionRepositoryTest.java](../../../../backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianPropositionRepositoryTest.java) is the first test of `ObsidianPropositionRepository`. It exercises the behavior named by that method: a saved proposition is a note named by its id in its contexts folder. Other tests in that file: `anEditMadeInObsidianCountsFromTheNextRead`, `aNoteThatNoLongerMakesAPropositionIsSkippedWithAWarningThatQuotesNothing`, `aDeletedNoteIsGoneAndItsIdIsNotGivenOutAgain`, `theCounterSurvivesARestartAndDeletions`, `aRestartAssignsAnIdNoNoteAlreadyHas`, `twoNotesClaimingOneIdLeaveTheOneNamedForItThenTheOneChangedLast`, `lastAccessTimesLiveBesideTheNotesAndMayGoMissing`, `aPropositionStaysInItsContext`, `aNoteCountsOnlyInTheFolderOfTheContextItNames`, `parallelSavesGetUniqueIds`, `twoRepositoriesShareOneVault`, `filesThatAreNotNotesAreLeftAlone`, `aContextFolderThatIsAFileFailsTheSaveNamingTheContext`, `theNoteNamedForItsIdOrElseTheOneChangedLastWinsWhicheverIsListedFirst`, `aNoteDeletedWhileItsFolderIsReadIsLeftOut`. [ObsidianPropositionRepositoryIT](../../../../backends/factory-obsidian/src/integration/java/com/davidparry/factory/adapter/obsidian/ObsidianPropositionRepositoryIT.java) also runs the 11 tests of [PropositionRepositoryContract](../../contract/PropositionRepositoryContract.md).
