# ContextBudget

Package `com.davidparry.factory.domain.model`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/model/ContextBudget.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/model/ContextBudget.java).

## The type

How one agent's calls may spend its model's window: what is usable, what the agent's system prompt, skills, tool schemas and output format take on every call, and what is reserved for the reply and tool results. What is left after the task input is what memory may use.

Public surface:

- `ContextBudget(int usable, int fixed, int reserved)`
- `static ContextBudget plan(String agent, String model, int usable, int fixed, int reserved)`: Fails when the agent cannot fit on the model before any memory or task is added.
- `static ContextBudget unbounded()`: For agents built without a model profile, such as in unit tests.
- `int promptCeiling()`: The most tokens a single request may hold: the usable tokens less those reserved.
- `int availableForMemory(int taskTokens)`: Tokens left for memory once the task input is counted; negative when the task input alone does not fit.

## Training

1. What is `ContextBudget` responsible for?
2. Which methods does `ContextBudget` expose?
3. What does the test `whatIsLeftForMemoryIsTheUsableWindowLessFixedReservedAndTask` cover?

### Answers

1. How one agent's calls may spend its model's window: what is usable, what the agent's system prompt, skills, tool schemas and output format take on every call, and what is reserved for the reply and tool results.
2. `plan`, `unbounded`, `promptCeiling`, `availableForMemory`.
3. `whatIsLeftForMemoryIsTheUsableWindowLessFixedReservedAndTask` in [factory-core/src/test/java/com/davidparry/factory/domain/model/ContextBudgetTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/model/ContextBudgetTest.java) is the first test of `ContextBudget`. It exercises the behavior named by that method: what is left for memory is the usable window less fixed reserved and task. Other tests in that file: `anAgentWhoseFixedCostAndReserveExceedTheWindowFailsAtComposition`, `anExactFitIsAllowed`, `refusesNonsensicalParts`, `unboundedLeavesRoomForAnything`.
