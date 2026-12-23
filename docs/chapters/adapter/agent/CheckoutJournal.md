# CheckoutJournal

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutJournal.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CheckoutJournal.java).

## The type

What one testing step's writes in one checkout replaced, so the step can be taken back. It holds every file the checkout had when the step's first write there began, outside the Git directory and build output, and a copy of each file a write may change or create, taken before the write: its content, or that it was not there. Taking the step back restores each copy and removes each file that was not there. A file a write reports changing that has no copy is taken as new when the checkout did not have it, and left as it is when it did. A path outside the checkout is ignored.

Package-private and protected members:

- `String EXISTED = "existed.json"`: The checkout's files when the journal began, relative to the checkout.
- `String INDEX = "index.json"`: Each path noted, oldest first, with the number of its copy, or none when it was not there.
- `String COPIES = "copies"`: The folder the copies are kept in, each named by its number.
- `static CheckoutJournal open(Path checkout, Path folder)`: The journal kept in `folder` for the checkout at `checkout`: the one a step began there, or a new one that lists the files the checkout has now.
- `static void drop(Path folder)`: Removes the journal kept in `folder`, leaving every file as the writes left it.
- `void note(String path)`: Keeps a copy of `path`, relative to the checkout, before a write that may change or create it.
- `void noteDelivery(Path path)`: Keeps a delivery backup only for a safe checkout path, failing closed rather than skipping it.
- `void noteTree(String directory)`: Keeps a copy of every file under `directory`, relative to the checkout.
- `void changed(String path)`: A write reported changing `path`: one with no copy is new, unless the checkout had it.
- `void undo()`: Restores each copy, newest first, removes each file that was not there, and then the journal's folder.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. CheckoutJournal uses `TypeReference` in this file.

## Training

1. What is `CheckoutJournal` responsible for?
2. Which package-private or protected methods does `CheckoutJournal` declare?
3. What does the test `aChangedFileIsRestoredFromItsFirstCopyAndANewOneIsRemoved` cover?

### Answers

1. What one testing step's writes in one checkout replaced, so the step can be taken back.
2. `open`, `drop`, `note`, `noteDelivery`, `noteTree`, `changed`, `undo`.
3. `aChangedFileIsRestoredFromItsFirstCopyAndANewOneIsRemoved` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/CheckoutJournalTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/CheckoutJournalTest.java) is the first test of `CheckoutJournal`. It exercises the behavior named by that method: a changed file is restored from its first copy and a new one is removed. Other tests in that file: `aJournalOpenedAgainFromItsFolderTakesBackWhatTheFirstOneNoted`, `droppingAJournalKeepsWhatTheWritesLeft`, `everyFileUnderADirectoryIsCopiedAndAReportedFileIsNewOnlyWhenTheCheckoutLackedIt`, `aPathOutsideTheCheckoutABlankOneOrADirectoryIsLeftAlone`, `aCheckoutThatIsNotThereListsNothingAndOneNamedLikeBuildOutputIsStillListed`, `aWriteThatCannotBeTakenBackFailsNamingTheFileAndKeepsTheJournal`, `deliveryJournalRejectsEscapingPathsAndRestoresOtherFilesAfterRollbackFailures`, `aJournalThatCannotBeKeptFailsNamingItsFolder`.
