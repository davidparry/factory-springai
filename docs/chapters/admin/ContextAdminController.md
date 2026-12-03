# ContextAdminController

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/ContextAdminController.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/ContextAdminController.java).

## The type

Replaces or deletes an Embabel memory context. Each entry is one object: its `type` names a factory class and its `payload` is that object as JSON, as `GET /api/admin/contexts/{id}` shows them. Its slice and producer are read from the object, so the ones supplied are not kept. An empty list clears the objects and leaves the id.

Annotations: `@RestController`, `@RequestMapping("/api/admin/contexts")`, `@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })`.

Public surface:

- `ContextAdminController(ContextRepository contexts, ContextCodec codec, JsonMapper json, PropositionRepository propositions)`
- `Entries replace(String id, Rewrite body)`: Replaces the objects of `id`.
- `void delete(String id)`: Deletes `id`.

Nested record `ContextAdminController.Rewrite`: The objects that should remain, in order.

- `Rewrite(List<Entry> entries)`

Nested record `Rewrite.Entry`: One object to store: its class and its JSON.

- `Entry(String slice, String type, String payload, String producer)`

Nested record `ContextAdminController.Entries`: The context after its objects were replaced.

- `Entries(String id, List<EntryView> entries)`

Nested record `ContextAdminController.EntryView`: One stored object.

- `EntryView(String slice, String type, String payload, String producer)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. ContextAdminController uses `HttpStatus` in this file.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. The `ContextAdminController` constructor takes `JsonMapper`.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. The `ContextAdminController` constructor takes `ContextRepository`.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. The `ContextAdminController` constructor takes `PropositionRepository`.

## Training

1. What is `ContextAdminController` responsible for?
2. Which methods does `ContextAdminController` expose?
3. What does the test `replacingTheObjectsReadsEachFromItsTypeAndAnEmptyListClearsThem` cover?

### Answers

1. Replaces or deletes an Embabel memory context.
2. `replace`, `delete`.
3. `replacingTheObjectsReadsEachFromItsTypeAndAnEmptyListClearsThem` in [factory-app/src/test/java/com/davidparry/factory/admin/ContextAdminControllerTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/ContextAdminControllerTest.java) is the first test of `ContextAdminController`. It exercises the behavior named by that method: replacing the objects reads each from its type and an empty list clears them. Other tests in that file: `anEntryOfAnotherTypeOrThatItsTypeCannotReadReplacesNothing`, `deletingRemovesTheContextAndAMissingOneIsLeftAlone`.
