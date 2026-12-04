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
- **Embabel contexts.** A Context is a named set of objects that outlives one run, and ContextRepository the SPI that stores contexts. The contexts a run names are on its blackboard from its start, and ContextPromotion adds the answers people gave once it completes, for later runs. FactoryContext carries the version a context was read at, each memory backend implements the SPI, CheckedContexts wraps each one, and ContextRepositoryContract holds them to the same behaviour. In `MemoryViews`: `Context` in `entries`.
- **DICE propositions.** One thing long-term memory holds: a statement with its context, confidence, decay, importance and status, and the entities it mentions. AnswerProposer and DecisionProposer make them from a completed run's answers and decisions, PropositionCodec writes them as JSON for the stores, and the admin API shows them. In `MemoryViews`: `EntityMention`, `MentionRole` and `Proposition` in `proposition`.
- **DICE proposition repository.** The SPI long-term memory is kept behind, read with a PropositionQuery by context, confidence, importance and order, and searched by meaning or by words. StoredPropositionRepository implements it once over each backend's proposition store, the memory backend uses DICE's InMemoryPropositionRepository, and PropositionRepositoryContract holds them all to the same behaviour. In `MemoryViews`: `PropositionQuery` in `levels`; `PropositionRepository` in `propositions` and the constructor.

## Training

1. What is `MemoryViews` responsible for?
2. Which package-private or protected methods does `MemoryViews` declare?
3. Which project types use `MemoryViews`?
4. Which Embabel pieces does `MemoryViews` use, and where?

### Answers

1. How the admin API shows a run's blackboard, a memory context and the long-term propositions of contexts.
2. `board`, `entries`, `levels`, `slice`, `producer`, `payload`, `proposition`.
3. [AdminController](AdminController.md) and [ContextAdminController](ContextAdminController.md).
4. Embabel contexts: `Context` in `entries`. DICE propositions: `EntityMention`, `MentionRole` and `Proposition` in `proposition`. DICE proposition repository: `PropositionQuery` in `levels`; `PropositionRepository` in `propositions` and the constructor.
