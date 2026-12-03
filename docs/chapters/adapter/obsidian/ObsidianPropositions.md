# ObsidianPropositions

Package `com.davidparry.factory.adapter.obsidian`. Source: [backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianPropositions.java](../../../../backends/factory-obsidian/src/main/java/com/davidparry/factory/adapter/obsidian/ObsidianPropositions.java).

## The type

DICE propositions as notes in an Obsidian vault, one note per proposition in a folder per context. Writes hold the vault's lock, so two processes on one host never interleave a write. A proposition's embedding and the last time it was read are kept beside the notes, so reading a note never rewrites it.

Public surface:

- `ObsidianPropositions(Path folder, EmbeddingService embeddings, Clock clock)`
- `void touchAccessed(Collection<String> ids)`: Records when each proposition was read beside its note, rather than rewriting the note.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. ObsidianPropositions uses `Logger` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. ObsidianPropositions uses `JsonNode` in this file.
- **Embabel common.** The model vocabulary under Embabel Agent: LlmOptions and the role a step asks for, the ModelSelectionCriteria the failover resolver picks a model by, the PricingModel each LlmService carries, the DecisionService the input screen asks its questions through, and the EmbeddingService DICE embeds propositions with. The `ObsidianPropositions` constructor takes `EmbeddingService`.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. ObsidianPropositions uses `Proposition` in this file.

## Training

1. What is `ObsidianPropositions` responsible for?
2. Which methods does `ObsidianPropositions` expose?
3. What does the test `aSavedPropositionIsANoteNamedByItsIdInItsContextsFolder` cover?

### Answers

1. DICE propositions as notes in an Obsidian vault, one note per proposition in a folder per context.
2. `touchAccessed`.
3. `aSavedPropositionIsANoteNamedByItsIdInItsContextsFolder` in [backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianPropositionsTest.java](../../../../backends/factory-obsidian/src/test/java/com/davidparry/factory/adapter/obsidian/ObsidianPropositionsTest.java) is the first test of `ObsidianPropositions`. It exercises the behavior named by that method: a saved proposition is a note named by its id in its contexts folder. Other tests in that file: `anEditMadeInObsidianCountsFromTheNextRead`, `aNoteThatNoLongerMakesAPropositionIsSkippedAndNeverWrittenOver`, `aNoteDeletedInObsidianIsGone`, `deletingAPropositionRemovesItsNoteAndWhatIsKeptBesideIt`, `twoNotesClaimingOneIdLeaveTheOneNamedForItThenTheOneChangedLast`, `lastAccessTimesLiveBesideTheNotesAndMayGoMissing`, `savingAgainForgetsWhenThePropositionWasLastRead`, `anAccessTimeThatCannotBeWrittenIsLoggedRatherThanThrown`, `aPropositionThatChangesContextMovesItsNote`, `aNoteCountsOnlyInTheFolderOfTheContextItNames`, `findsPropositionsByMeaningFromTheEmbeddingsKeptBesideTheNotes`, `parallelSavesKeepEveryNoteWhole`, `twoRepositoriesShareOneVault`, `filesThatAreNotNotesAreLeftAlone`, `aContextFolderThatIsAFileFailsTheSaveNamingTheProposition`.
