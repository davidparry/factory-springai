# AdminController

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/AdminController.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/AdminController.java).

## The type

The admin API for the factory: passes, their replay, and the judgments and pull requests that came out of them. A work's memory is read from Embabel: its run's process and blackboard, the Embabel contexts it read, and the DICE propositions those contexts hold. Metrics are read from this process. Nothing here links to Grafana.

Annotations: `@RestController`, `@RequestMapping("/api/admin")`, `@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })`.

Public surface:

- `AdminController(ImprovementStore store, Environment environment, MeterRegistry meters, Runs runs, ContextRepository contexts, PropositionRepository propositions, JsonMapper json, LocalChanges local)`
- `Overview overview()`: Backends, pass counts, and the factory's `app.ai` and Embabel's meters this process is publishing.
- `List<RunSummary> runs()`: Every recorded pass, oldest first.
- `RunDetail run(UUID id)`: One pass, its ordered replay and its judgments.
- `List<EventView> events()`: Lifecycle of every finished pass: the dossier was stored, judgment started and was written, and either a pull request was opened or the instructions were stored.
- `List<ImprovementView> improvements()`: Every suggestion, with the conversation stored as its evidence.
- `void deleteImprovement(UUID id, String agent)`: Removes one suggestion.
- `WorkView work(String work)`: The run's blackboard and the passes that share one work id.
- `ContextView context(String id)`: One context, its long-term propositions, and the passes whose session includes it.

Nested record `AdminController.Overview`:

- `Overview(Map<String, String> backends, Map<String, Long> runsByState, List<String> meters)`

Nested record `AdminController.RunSummary`:

- `RunSummary(UUID id, String work, String status, String state, String opened, String metrics, MemoryAreas memory)`

Nested record `AdminController.MemoryAreas`: The run's token total and the three memory areas for one work: its blackboard, the contexts that outlive it, and the long-term propositions grouped by level.

- `MemoryAreas(Long tokensSpent, List<String> sessionContexts, List<BoardEntryView> board, List<ContextArea> contexts, List<LevelView> longTerm)`

Nested record `AdminController.BoardEntryView`: One object the run's blackboard shows.

- `BoardEntryView(long sequence, String slice, String type, String payload, String producer, boolean hidden)`

Nested record `AdminController.ContextArea`: One memory context the run draws on, with the objects it holds.

- `ContextArea(String id, List<ContextEntryView> entries)`

Nested record `AdminController.ContextEntryView`: One object a context holds.

- `ContextEntryView(String slice, String type, String payload, String producer)`

Nested record `AdminController.LevelView`: Long-term propositions of one level.

- `LevelView(int level, List<PropositionView> propositions)`

Nested record `AdminController.PropositionView`: One DICE proposition, its status in lower case.

- `PropositionView(String id, String context, String subject, String text, String type, int level, String status)`

Nested record `AdminController.TurnView`:

- `TurnView(long sequence, String kind, String agent, Integer attempt, String parentAgent, String model, String payload)`

Nested record `AdminController.JudgmentView`: One agent's judgment, including the local branch, the diff, and the files it proposed.

- `JudgmentView(String agent, String verdict, String changeKind, String suggestion, String pullRequest, String publishNote, String branch, String diff, List<FileEditView> edits)`

Nested record `AdminController.RunDetail`:

- `RunDetail(RunSummary run, List<TurnView> turns, List<JudgmentView> judgments)`

Nested record `AdminController.EventView`:

- `EventView(UUID passId, String work, long sequence, String detail)`

Nested record `AdminController.ImprovementView`: One suggestion and the conversation stored as the evidence the improvement workflow read.

- `ImprovementView(UUID passId, String work, String state, List<String> contexts, String agent, String verdict, String changeKind, String suggestion, String pullRequest, String publishNote, String branch, String diff, List<FileEditView> edits, List<TurnView> evidence)`

Nested record `AdminController.FileEditView`: One file a suggestion proposes to write.

- `FileEditView(String path, String content)`

Nested record `AdminController.WorkView`: The ids that connect passes sharing one work to that work's blackboard and contexts.

- `WorkView(String work, MemoryAreas memory, List<RunLink> runs)`

Nested record `AdminController.ContextView`: A context, the long-term propositions drawn for it, and the passes whose session includes it.

- `ContextView(String id, List<ContextEntryView> entries, List<LevelView> longTerm, List<RunLink> runs)`

Nested record `AdminController.RunLink`: A pass id, the work it belongs to, and where that pass stopped.

- `RunLink(UUID id, String work, String status, String state)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. The `AdminController` constructor takes `Environment`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. The `AdminController` constructor takes `JsonMapper`.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. The `AdminController` constructor takes `ContextRepository`.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. The `AdminController` constructor takes `PropositionRepository`.
- **Micrometer.** MeterRegistry, Counter, Timer, MeterFilter, and ObservationRegistry. AppMeters names the factory's own meters and the only tag keys they may carry, MetricTagGuard keeps unbounded tags off them, and the Prometheus registry publishes them beside Embabel's embabel.* meters. The model services are built with the application's ObservationRegistry, so each chat call is also timed under Spring AI's own name. The `AdminController` constructor takes `MeterRegistry`.

## Training

1. What is `AdminController` responsible for?
2. Which methods does `AdminController` expose?
3. What does the test `passesJudgmentsAndTheWorksMemoryAreReturned` cover?

### Answers

1. The admin API for the factory: passes, their replay, and the judgments and pull requests that came out of them.
2. `overview`, `runs`, `run`, `events`, `improvements`, `deleteImprovement`, `work`, `context`.
3. `passesJudgmentsAndTheWorksMemoryAreReturned` in [factory-app/src/test/java/com/davidparry/factory/admin/AdminControllerTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/AdminControllerTest.java) is the first test of `AdminController`. It exercises the behavior named by that method: passes judgments and the works memory are returned. Other tests in that file: `whatTheStoreAndTheRunsDoNotHaveIsNotFound`, `aWorkWithARunButNoPassShowsItsBoard`, `aTokenIsRequiredWhenOneIsSet`.
