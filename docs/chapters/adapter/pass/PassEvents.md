# PassEvents

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/PassEvents.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/PassEvents.java).

## The type

What the factory does when a run reaches a point someone should hear about: when it starts waiting for a person it sends the request's link and publishes the wait; when it completes it archives the run, copies the person's answers into its memory contexts, leaves what it learned in long-term memory, and publishes the outcome. A failure here is logged and never fails the run.

Public surface:

- `PassEvents(RunStates states, HumanDesk desk, RunNotice notice, RunArchive archive, ContextPromotion promotion, RunLearning learning, JsonMapper json)`
- `void onProcessEvent(AgentProcessEvent event)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **SLF4J.** The logging API. Adapters log. The domain does not. PassEvents uses `Logger` in this file.
- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. PassEvents implements `AgenticEventListener`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. The `PassEvents` constructor takes `JsonMapper`.

## Training

1. What is `PassEvents` responsible for?
2. Which methods does `PassEvents` expose?
3. Which project types use `PassEvents`?

### Answers

1. What the factory does when a run reaches a point someone should hear about: when it starts waiting for a person it sends the request's link and publishes the wait; when it completes it archives the run, copies the person's answers into its memory contexts, leaves what it learned in long-term memory, and publishes the outcome.
2. `onProcessEvent`.
3. [RunConfig](../../config/RunConfig.md).
