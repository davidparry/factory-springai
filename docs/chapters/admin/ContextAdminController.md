# ContextAdminController

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/ContextAdminController.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/ContextAdminController.java).

## The type

Edits, replaces or deletes a memory context under its lock, the one a run takes to add what it learned. An edit names the `MemoryContext.version()` it was made against and is refused once another write has landed; a replacement may name one too. Bindings are kept. An empty replacement clears the entries and leaves the id.

Annotations: `@RestController`, `@RequestMapping("/api/admin/contexts")`, `@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })`.

Public surface:

- `ContextAdminController(ContextRepository contexts, ContextLocks locks, Clock clock)`
- `Entries edit(String id, Edits body)`: Makes a person's edits to `id`: what they add or correct is theirs, and a corrected entry still names the board entry it came from.
- `Entries replace(String id, Rewrite body)`: Replaces the entries of `id` and keeps its bindings.
- `void delete(String id)`: Deletes `id`.

Nested record `ContextAdminController.Rewrite`: The entries that should remain, in order, and optionally the version they replace.

- `Rewrite(String version, List<Entry> entries)`

Nested record `Rewrite.Entry`: One entry to store.

- `Entry(String slice, String type, String payload, String producer)`

Nested record `ContextAdminController.Edits`: Edits made together against `version` of the context.

- `Edits(String version, List<Edit> edits)`

Nested record `Edits.Edit`: One edit: `add` with a slice, type and payload, `correct` with an entry's position and what it says instead, or `revoke` with an entry's position.

- `Edit(String kind, Integer position, String slice, String type, String payload)`

Nested record `ContextAdminController.Entries`: The context after the write: its new version and its entries.

- `Entries(String id, String version, List<EntryView> entries)`

Nested record `ContextAdminController.EntryView`: One stored entry, with the board entry it came from as `work#sequence`, if any.

- `EntryView(String slice, String type, String payload, String producer, String origin)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ContextAdminController uses `HttpStatus` in this file.

## Training

1. What is `ContextAdminController` responsible for?
2. Which methods does `ContextAdminController` expose?
3. What does the test `aPersonsEditsAreMadeTogetherAgainstTheVersionTheyRead` cover?

### Answers

1. Edits, replaces or deletes a memory context under its lock, the one a run takes to add what it learned.
2. `edit`, `replace`, `delete`.
3. `aPersonsEditsAreMadeTogetherAgainstTheVersionTheyRead` in [factory-app/src/test/java/com/davidparry/factory/admin/ContextAdminControllerTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/ContextAdminControllerTest.java): A correction keeps the entry's place and the board entry it came from, a revocation removes an entry, and an addition follows the rest; each is the person's, and the bindings stay. Other tests in that file: `anEditMadeAgainstAVersionAnotherWriteReplacedIsAConflictAndChangesNothing`, `anEditWithoutAVersionOrAnyEditOrWithAnEditItCannotMakeIsRefused`, `replacingEntriesKeepsTheBindingsAndAnEmptyListClearsThem`, `anEntryARewriteKeepsStillNamesTheBoardEntryItCameFrom`, `aRewriteWithoutABodyOrWithoutEntriesClearsTheEntries`, `deletingRemovesTheContextUnderItsLockAndAMissingOneIsLeftAlone`.
