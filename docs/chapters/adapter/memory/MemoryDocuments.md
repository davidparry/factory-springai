# MemoryDocuments

Package `com.davidparry.factory.adapter.memory`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/memory/MemoryDocuments.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/memory/MemoryDocuments.java).

## The type

Board entries, context entries and propositions as plain field maps, so every document backend stores the same fields under the same names. Values are strings, numbers, booleans and lists of maps. Each `Instant` is an ISO-8601 string, which keeps every digit it has; a number is read back from any `Number` the backend returns, or from the number written as text.

Public surface:

- `static Map<String, Object> entry(MemoryEntry entry)`
- `static MemoryEntry entry(Map<String, ?> fields)`
- `static Map<String, Object> contextEntry(ContextEntry entry)`
- `static ContextEntry contextEntry(Map<String, ?> fields)`
- `static String contentKey(ContextEntry entry)`: The same key for two entries exactly when `ContextEntry.sameContentAs` holds, so a store can refuse a second copy natively: as a set member, a unique index or a document id.
- `static Map<String, Object> proposition(Proposition proposition)`
- `static Proposition proposition(Map<String, ?> fields)`

## Training

1. What is `MemoryDocuments` responsible for?
2. Which methods does `MemoryDocuments` expose?
3. What does the test `aBoardEntryComesBackWithEveryField` cover?

### Answers

1. Board entries, context entries and propositions as plain field maps, so every document backend stores the same fields under the same names.
2. `entry`, `contextEntry`, `contentKey`, `proposition`.
3. `aBoardEntryComesBackWithEveryField` in [factory-core/src/test/java/com/davidparry/factory/adapter/memory/MemoryDocumentsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/memory/MemoryDocumentsTest.java) is the first test of `MemoryDocuments`. It exercises the behavior named by that method: a board entry comes back with every field. Other tests in that file: `aContextEntryComesBackWithEveryField`, `entriesWithTheSameContentShareAContentKeyWhoeverAddedThemAndWhen`, `aContentKeyKeepsTheFieldsApartSoTheirBoundariesCannotBeShifted`, `aPropositionComesBackWithItsSourcesAndTimes`, `numbersAreReadFromWhicheverFormTheBackendReturns`, `aPinStoredAsTextIsReadAndSourcesThatAreNotRefsAreLeftOut`, `aDocumentMissingAFieldIsReportedByName`.
