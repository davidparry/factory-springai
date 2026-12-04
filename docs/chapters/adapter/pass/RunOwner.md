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

- **Embabel platform and processes.** The AgentPlatform holds the agents and runs their processes. createAgentProcess starts one from ProcessOptions, which carry its Budget, its early-termination policies, its tool-call context, its context id and the Identities it runs for, and run carries it on the caller's thread until it reaches a goal, waits or stops. EmbabelRuns starts, resumes and restarts each pass this way, with the run's owner as its User, and binds the requirements onto the process so its event listeners hear them; AgentInvocation runs the improvement agent to its goal in one call. In `RunOwner`: `User`, which `RunOwner` implements.

## Training

1. What is `RunOwner` responsible for?
2. Which methods does `RunOwner` expose?
3. What does the test `anOwnerIsKnownByItsIdAndCarriesNoEmail` cover?
4. Which Embabel pieces does `RunOwner` use, and where?

### Answers

1. The person a run is for, as Embabel's process identities carry it.
2. `getId`, `getDisplayName`, `getUsername`, `getEmail`.
3. `anOwnerIsKnownByItsIdAndCarriesNoEmail` in [factory-core/src/test/java/com/davidparry/factory/adapter/pass/RunOwnerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/RunOwnerTest.java) is the first test of `RunOwner`. It exercises the behavior named by that method: an owner is known by its id and carries no email.
4. Embabel platform and processes: `User`, which `RunOwner` implements.
