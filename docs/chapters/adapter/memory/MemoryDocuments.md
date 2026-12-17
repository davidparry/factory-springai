# MemoryDocuments

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/MemoryDocuments.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/MemoryDocuments.java).

## The type

Board entries, context entries, propositions and episodes as plain field maps, so every document backend stores the same fields under the same names. Values are strings, numbers, booleans and lists of them or of maps. Each `Instant` is an ISO-8601 string, which keeps every digit it has; a number is read back from any `Number` the backend returns, or from the number written as text.

Public surface:

- `static Map<String, Object> entry(MemoryEntry entry)`
- `static MemoryEntry entry(Map<String, ?> fields)`
- `static Map<String, Object> contextEntry(ContextEntry entry)`
- `static ContextEntry contextEntry(Map<String, ?> fields)`: The context entry `fields` hold; one stored before origins were kept has none.
- `static String contentKey(ContextEntry entry)`: The same key for two entries exactly when `ContextEntry.sameContentAs` holds, so a store can refuse a second copy natively: as a set member, a unique index or a document id.
- `static Map<String, Object> proposition(Proposition proposition)`
- `static Proposition proposition(Map<String, ?> fields)`: The proposition `fields` hold.
- `static Map<String, Object> episode(Episode episode)`: The episode's fields, with its `id`, the `partition` every episode one query reads shares, and the `recencyKey` a store sorts that partition by.
- `static Episode episode(Map<String, ?> fields)`: The episode `fields` hold; the id, partition and recency key follow from the rest.
- `static String episodePartition(EpisodeQuery query)`: The `partition` of every episode the query reads: its tenant, factory, project, agent and version.
- `static String recencyKey(Episode episode)`: Text that sorts episodes in `Episode.NEWEST_FIRST` order: twenty digits that fall as the end rises, to the microsecond, then the id.

## Training

1. What is `MemoryDocuments` responsible for?
2. Which methods does `MemoryDocuments` expose?
3. What does the test `aBoardEntryComesBackWithEveryField` cover?

### Answers

1. Board entries, context entries, propositions and episodes as plain field maps, so every document backend stores the same fields under the same names.
2. `entry`, `contextEntry`, `contentKey`, `proposition`, `episode`, `episodePartition`, `recencyKey`.
3. `aBoardEntryComesBackWithEveryField` in [factory-core/src/test/java/com/davidparry/factory/adapter/memory/MemoryDocumentsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/memory/MemoryDocumentsTest.java) is the first test of `MemoryDocuments`. It exercises the behavior named by that method: a board entry comes back with every field. Other tests in that file: `aContextEntryComesBackWithEveryField`, `aContextEntryKeepsTheBoardEntryItCameFromEvenWhenTheSequenceComesBackAsText`, `entriesWithTheSameContentShareAContentKeyWhoeverAddedThemAndWhen`, `aContentKeyKeepsTheFieldsApartSoTheirBoundariesCannotBeShifted`, `aPropositionComesBackWithItsSourcesAndTimes`, `numbersAreReadFromWhicheverFormTheBackendReturns`, `aPinStoredAsTextIsReadAndSourcesThatAreNotRefsAreLeftOut`, `aPropositionKeepsItsAuthorityWhenItHeldAndTheOriginGroupsOfItsSources`, `aPropositionStoredBeforeAuthorityAndValidityTakesItsProducersAuthorityAndHoldsFromItsCreation`, `anEpisodeComesBackWithEveryFieldAndLeavesOutTheOnesItLacks`, `anEpisodesNumbersAreReadFromWhicheverFormTheBackendReturns`, `anEpisodeWithoutItsListsOrWithAWordAmongItsEvidenceIsRefusedByName`, `episodesShareAPartitionExactlyWhenOneQueryReadsThemWhateverRepositoryEachRunRead`, `recencyKeysSortAsTextInTheOrderAQueryReturns`, `aDocumentMissingAFieldIsReportedByName`.
