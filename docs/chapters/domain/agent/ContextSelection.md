# ContextSelection

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/ContextSelection.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/ContextSelection.java).

## The type

The memory a selector chose when eligible memory overflowed the budget.

Public surface:

- `ContextSelection(List<String> ids, double confidence, String reason)`
- `double MIN_CONFIDENCE = 0.6`: The confidence a selection must exceed to be used: Embabel's ranker cut-off.
- `boolean acceptableFor(Map<String, ContextCandidate> offered, int room)`: Whether this selection may be used for these candidates and this much room.

## Training

1. What is `ContextSelection` responsible for?
2. Which methods does `ContextSelection` expose?
3. What does the test `aSelectionWithoutIdsOrAReasonHasNone` cover?

### Answers

1. The memory a selector chose when eligible memory overflowed the budget.
2. `acceptableFor`.
3. `aSelectionWithoutIdsOrAReasonHasNone` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/ContextSelectionTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ContextSelectionTest.java) is the first test of `ContextSelection`. It exercises the behavior named by that method: a selection without ids or a reason has none.
