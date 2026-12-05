# ContextAdminController

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/ContextAdminController.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/ContextAdminController.java).

## The type

Replaces or deletes a memory context. Bindings are kept when the entries are replaced. An empty list clears the entries and leaves the id.

Annotations: `@RestController`, `@RequestMapping("/api/admin/contexts")`, `@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })`.

Public surface:

- `ContextAdminController(ContextRepository contexts, Clock clock)`
- `Entries replace(String id, Rewrite body)`: Replaces the entries of `id` and keeps its bindings.
- `void delete(String id)`: Deletes `id`.

Nested record `ContextAdminController.Rewrite`: The entries that should remain, in order.

- `Rewrite(List<Entry> entries)`

Nested record `Rewrite.Entry`: One entry to store.

- `Entry(String slice, String type, String payload, String producer)`

Nested record `ContextAdminController.Entries`: The context after its entries were replaced.

- `Entries(String id, List<EntryView> entries)`

Nested record `ContextAdminController.EntryView`: One stored entry.

- `EntryView(String slice, String type, String payload, String producer)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ContextAdminController uses `HttpStatus` in this file.

## Training

1. What is `ContextAdminController` responsible for?
2. Which methods does `ContextAdminController` expose?
3. What does the test `replacingEntriesKeepsTheBindingsAndAnEmptyListClearsThem` cover?

### Answers

1. Replaces or deletes a memory context.
2. `replace`, `delete`.
3. `replacingEntriesKeepsTheBindingsAndAnEmptyListClearsThem` in [factory-app/src/test/java/com/davidparry/factory/admin/ContextAdminControllerTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/ContextAdminControllerTest.java) is the first test of `ContextAdminController`. It exercises the behavior named by that method: replacing entries keeps the bindings and an empty list clears them. Other tests in that file: `aRewriteWithoutABodyOrWithoutEntriesClearsTheEntries`, `deletingRemovesTheContextAndAMissingOneIsLeftAlone`.
