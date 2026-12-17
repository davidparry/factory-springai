# ContextPlan

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/ContextPlan.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/ContextPlan.java).

## The type

The user message the planner built, and what it kept and left out.

Public surface:

- `ContextPlan(String userMessage, List<String> included, List<String> omitted, int memoryTokens, int memoryBudget, int taskTokens, Outcome outcome, String fingerprint, ContextSelection selection)`
- `int estimatedTokens()`

Nested enum `ContextPlan.Outcome`: How the memory was chosen.

- `FIT`: Every eligible entry fit.
- `SELECTED`: Memory overflowed and the selector's choice was used.
- `FALLBACK`: Memory overflowed and the deterministic fill decided.
- `String code()`: The meter's outcome tag.

## Training

1. What is `ContextPlan` responsible for?
2. Which methods does `ContextPlan` expose?
3. What does the test `whenMemoryOverflowsTheNewestEntriesAreKeptAndTheRestAreNamed` cover?

### Answers

1. The user message the planner built, and what it kept and left out.
2. `estimatedTokens`.
3. `whenMemoryOverflowsTheNewestEntriesAreKeptAndTheRestAreNamed` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/ContextPlannerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ContextPlannerTest.java): With no selector choice, the `ContextPlan` falls back to the newest entries that fit, shows them oldest first, names the rest in an omitted-memory note, and keeps its estimate within the budget.
