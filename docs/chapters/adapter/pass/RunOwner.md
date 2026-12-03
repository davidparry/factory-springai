# RunOwner

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/RunOwner.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/RunOwner.java).

## The type

The person a run is for, as Embabel's process identities carry it. A snapshot does not keep identities, so the run's `RunGovernance` on its blackboard stays the record of its owner.

Public surface:

- `RunOwner(String id)`
- `String getId()`
- `String getDisplayName()`
- `String getUsername()`
- `String getEmail()`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Embabel Agent.** Runs the factory pass. FactoryPass is an @Agent whose @Action methods move a run between @State records; the AgentPlatform starts it as an AgentProcess on its own Blackboard, plans the next action after each one, and stops it at its Budget or at an EarlyTerminationPolicy. The Ai and PromptRunner interfaces render a step's template on its role's LlmService and bind the reply, asking again when it breaks a constraint. Awaitables hold a run for a person, AgentProcessSnapshotStore and ContextRepository are the SPIs every memory backend implements, Tool, DelegatingTool and @LlmTool are the tools a step may call, and the AgenticEventListener events drive the notices, the archive, board events and the factory's meters. RunOwner implements `User`.

## Training

1. What is `RunOwner` responsible for?
2. Which methods does `RunOwner` expose?
3. What does the test `anOwnerIsKnownByItsIdAndCarriesNoEmail` cover?

### Answers

1. The person a run is for, as Embabel's process identities carry it.
2. `getId`, `getDisplayName`, `getUsername`, `getEmail`.
3. `anOwnerIsKnownByItsIdAndCarriesNoEmail` in [factory-core/src/test/java/com/davidparry/factory/adapter/pass/RunOwnerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/RunOwnerTest.java) is the first test of `RunOwner`. It exercises the behavior named by that method: an owner is known by its id and carries no email.
