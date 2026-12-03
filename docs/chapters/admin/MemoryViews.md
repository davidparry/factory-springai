# MemoryViews

Package `com.davidparry.factory.admin`. Source: [factory-app/src/main/java/com/davidparry/factory/admin/MemoryViews.java](../../../factory-app/src/main/java/com/davidparry/factory/admin/MemoryViews.java).

## The type

How the admin API shows a run's blackboard, a memory context and the long-term propositions of contexts. An object's slice is its type's name within its package, such as `PriorAnswer` or `Stage.Screening`; its type is the class name a context is stored and rewritten with; its producer is the person or context it came from, or the factory pass for everything the run itself added.

Package-private and protected members:

- `int PROPOSITIONS = 200`: The most propositions one context shows.
- `String PROPOSITION = "proposition"`
- `List<AdminController.BoardEntryView> board(List<Object> objects)`: The objects of a run's blackboard, numbered from 1 in the order they were added.
- `List<AdminController.ContextEntryView> entries(Context context)`: The objects `context` holds, oldest first; none when it does not exist.
- `List<AdminController.LevelView> levels(List<String> contexts)`: Every proposition of `contexts`, newest first within each level, the levels in order.
- `static String slice(Object value)`: `value`'s type, named within its package, a nested type after the one enclosing it.
- `static String producer(Object value)`
- `String payload(Object value)`: `value` as JSON, or as its text when it does not write as JSON.
- `static AdminController.PropositionView proposition(Proposition proposition)`: Its subject is what its first subject mention resolves to, and its type that mention's type: a question for an answer a person gave, the requirements for a readiness verdict.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. MemoryViews uses `JacksonException` in this file.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. MemoryViews uses `Context` in this file.
- **DICE.** Long-term memory as Embabel's DICE keeps it: a Proposition with its confidence, decay and pinning, the PropositionRepository SPI every long-term backend implements with embedding search, PropositionQuery, the LLM reviser that merges, reinforces or contradicts what a run proposes, the passes that abstract, resolve contradictions and decay, and Memory, which gives a step its key propositions and a search tool. MemoryViews uses `EntityMention` in this file.

## Training

1. What is `MemoryViews` responsible for?
2. Which package-private or protected methods does `MemoryViews` declare?
3. Which project types use `MemoryViews`?

### Answers

1. How the admin API shows a run's blackboard, a memory context and the long-term propositions of contexts.
2. `board`, `entries`, `levels`, `slice`, `producer`, `payload`, `proposition`.
3. [AdminController](AdminController.md) and [ContextAdminController](ContextAdminController.md).
