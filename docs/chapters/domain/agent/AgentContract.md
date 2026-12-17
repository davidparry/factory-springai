# AgentContract

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentContract.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AgentContract.java).

## The type

What an agent's step promises, from its pack's front matter: the version of its contract, which memory recorded under another version is not reused across, and the checks that must be bound to it before the factory starts.

Public surface:

- `AgentContract(int version, List<CheckId> requiredChecks)`
- `static AgentContract defaults()`: Version 1, requiring no check.

## Training

1. What is `AgentContract` responsible for?
2. Which methods does `AgentContract` expose?
3. What does the test `aPackThatSaysNothingIsOnVersionOneRequiringNoCheck` cover?

### Answers

1. What an agent's step promises, from its pack's front matter: the version of its contract, which memory recorded under another version is not reused across, and the checks that must be bound to it before the factory starts.
2. `defaults`.
3. `aPackThatSaysNothingIsOnVersionOneRequiringNoCheck` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentContractTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AgentContractTest.java) is the first test of `AgentContract`. It exercises the behavior named by that method: a pack that says nothing is on version one requiring no check. Other tests in that file: `aContractStartsAtVersionOneAndListsEachCheckOnce`.
