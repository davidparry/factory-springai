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
- **Embabel events.** What Embabel tells its AgenticEventListeners about each process, on the process's own thread: a process waiting, completing, failing or being stopped, an object added to or bound on its blackboard, an action starting and finishing, and each model call with its reply or failure. PassEvents sends the notices and archives a completed run, BoardEventPublisher sends board events, FactoryMeters counts the factory's meters, ModelEvents cools down a failing model and adds up a call's spend, and ReplayRecorder records a pass for the improvement loop. In `PassEvents`: `AbstractAgentProcessEvent`, `AgentProcessCompletedEvent`, `AgentProcessEvent` and `AgentProcessWaitingEvent` in `onProcessEvent`; `AgenticEventListener`, which `PassEvents` implements.
- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `PassEvents`: `AgentProcess` in `onProcessEvent`, `waited`, `completed`, `learn` and `summary`.
- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. The `PassEvents` constructor takes `JsonMapper`.

## Training

1. What is `PassEvents` responsible for?
2. Which methods does `PassEvents` expose?
3. Which project types use `PassEvents`?
4. Which Embabel pieces does `PassEvents` use, and where?

### Answers

1. What the factory does when a run reaches a point someone should hear about: when it starts waiting for a person it sends the request's link and publishes the wait; when it completes it archives the run, copies the person's answers into its memory contexts, leaves what it learned in long-term memory, and publishes the outcome.
2. `onProcessEvent`.
3. [RunConfig](../../config/RunConfig.md).
4. Embabel events: `AbstractAgentProcessEvent`, `AgentProcessCompletedEvent`, `AgentProcessEvent` and `AgentProcessWaitingEvent` in `onProcessEvent`; `AgenticEventListener`, which `PassEvents` implements. Embabel platform and processes: `AgentProcess` in `onProcessEvent`, `waited`, `completed`, `learn` and `summary`.
