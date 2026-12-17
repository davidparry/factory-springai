# AdminController

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/AdminController.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/AdminController.java).

## The type

The admin API for the factory: passes, their replay, and the judgments and pull requests that came out of them. Metrics are read from this process. Nothing here links to Grafana.

Annotations: `@RestController`, `@RequestMapping("/api/admin")`, `@CrossOrigin(origins = { "http://localhost:5173", "http://127.0.0.1:5173" })`.

Public surface:

- `AdminController(ImprovementStore store, Environment environment, MeterRegistry meters, MemoryStore boards, ContextRepository contexts, PropositionRepository propositions, MemoryCodec codec, LocalChanges local, MemoryScope scope)`
- `Overview overview()`: Backends, pass counts and the `app.ai` meters this process is publishing.
- `List<RunSummary> runs()`: Every recorded pass, oldest first.
- `RunDetail run(UUID id)`: One pass, its ordered replay and its judgments.
- `List<EventView> events()`: Lifecycle of every finished pass: the dossier was stored, judgment started and was written, and either a pull request was opened or the instructions were stored.
- `List<ImprovementView> improvements()`: Every suggestion, with the conversation stored as its evidence.
- `void deleteImprovement(UUID id, String agent)`: Removes one suggestion.
- `WorkView work(String work)`: The board and the passes that share one work id.
- `ContextView context(String id)`: One context, the version a typed edit names, its long-term propositions, and the passes whose session includes it.

Nested record `AdminController.Overview`:

- `Overview(Map<String, String> backends, Map<String, Long> runsByState, List<String> meters)`

Nested record `AdminController.RunSummary`:

- `RunSummary(UUID id, String work, String status, String state, String opened, String metrics, MemoryAreas memory)`

Nested record `AdminController.MemoryAreas`: The session token total, whose memory it is, and the three memory areas for one work: the board, the contexts that outlive it, and the long-term propositions grouped by level.

- `MemoryAreas(Long tokensSpent, ScopeView scope, Long sessionGeneration, List<String> sessionContexts, List<BoardEntryView> board, List<ContextArea> contexts, List<LevelView> longTerm)`

Nested record `AdminController.ScopeView`: Whose memory a run's episodes are: the repository is null when its start named none it may read.

- `ScopeView(String tenant, String factory, String project, String repository)`

Nested record `AdminController.BoardEntryView`: One board entry, hidden ones included.

- `BoardEntryView(long sequence, String slice, String type, String payload, String producer, boolean hidden)`

Nested record `AdminController.ContextArea`: One memory context the session draws on, with the entries it holds.

- `ContextArea(String id, List<ContextEntryView> entries)`

Nested record `AdminController.ContextEntryView`: One entry copied between a context and a board, with the board entry it came from as `work#sequence`.

- `ContextEntryView(String slice, String type, String payload, String producer, String origin)`

Nested record `AdminController.LevelView`: Long-term propositions of one level.

- `LevelView(int level, List<PropositionView> propositions)`

Nested record `AdminController.PropositionView`: One long-term proposition, with the authority it counts with against a disagreeing one.

- `PropositionView(UUID id, String context, String subject, String text, String type, int level, String authority, String status)`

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

Nested record `AdminController.WorkView`: The ids that connect passes sharing one work to that work's board and contexts.

- `WorkView(String work, MemoryAreas memory, List<RunLink> runs)`

Nested record `AdminController.ContextView`: A context, the long-term propositions drawn for it, and the passes whose session includes it.

- `ContextView(String id, String version, List<ContextEntryView> entries, List<LevelView> longTerm, List<RunLink> runs)`

Nested record `AdminController.RunLink`: A pass id, the work it belongs to, and where that pass stopped.

- `RunLink(UUID id, String work, String status, String state)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. The `AdminController` constructor takes `Environment`.
- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. The `AdminController` constructor takes `MeterRegistry`.

## Training

1. What is `AdminController` responsible for?
2. Which methods does `AdminController` expose?
3. What does the test `theViewsShowScopeAuthorityStatusGenerationVersionAndOrigin` cover?

### Answers

1. The admin API for the factory: passes, their replay, and the judgments and pull requests that came out of them.
2. `overview`, `runs`, `run`, `events`, `improvements`, `deleteImprovement`, `work`, `context`.
3. `theViewsShowScopeAuthorityStatusGenerationVersionAndOrigin` in [factory-app/src/test/java/com/davidparry/factory/admin/AdminControllerTest.java](../../../factory-app/src/test/java/com/davidparry/factory/admin/AdminControllerTest.java): A run's memory names whose it is, with the repository only when the run may read it, and the newest session projection; a context shows its version and where each entry came from, and a statement the authority it counts with. Other tests in that file: `runsAndJudgmentsAreReturned`, `theBoardLeavesOutTheRunEnginesCheckpoints`, `anOpenPassHasNoStatusOrEventsAndAPendingOneShowsOnlyItsDossier`, `unknownWorkAnUnknownContextAndAMissingSuggestionAreNotFound`, `aContextIsFoundThroughTheRunsThatUsedItOrThroughItsPropositionsAlone`, `theSessionTakesInEachContextItsBoardEntriesCameFromOnce`, `aTokenIsRequiredWhenOneIsSet`.
