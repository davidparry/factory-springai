# AskCondition

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AskCondition.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AskCondition.java).

## The type

When a rule in a pack's `human` block asks a person. `Always` and `Output` review a successful try; `Confirm` asks before design; `Failed` and `Tries` decide on a failure.

Public surface:

- `Set<String> COUNTABLE = Set.of("semantic", "transient")`: The failure kinds a `Tries` rule may count.
- `AskKind kind()`: The side the condition asks on.
- `String code()`: `always`, `output`, `confirm`, `failed` or `tries`, as a pack writes it.

Nested record `AskCondition.Always`: After every successful try.

- `Always()`
- `AskKind kind()`
- `String code()`

Nested record `AskCondition.Output`: After a successful try whose output matches `schema`, a JSON Schema the loader compiled into `check`.

- `Output(String schema, OutputCheck check)`
- `AskKind kind()`
- `String code()`

Nested record `AskCondition.Confirm`: Before the first design step, on the asks the catalog step recorded in the spec catalog: design does not start from them until a person confirms them.

- `Confirm()`
- `AskKind kind()`
- `String code()`

Nested record `AskCondition.Failed`: Where the step would otherwise end the run: failed, or escalated after failures in a row.

- `Failed()`
- `AskKind kind()`
- `String code()`

Nested record `AskCondition.Tries`: On the `tries`-th failed try in a row since the last success or decision, counting only failures of `kinds`.

- `Tries(int tries, Set<String> kinds)`
- `AskKind kind()`
- `String code()`

Implemented by [AskCondition.Always](AskCondition.md), [AskCondition.Confirm](AskCondition.md), [AskCondition.Failed](AskCondition.md), [AskCondition.Output](AskCondition.md) and [AskCondition.Tries](AskCondition.md).

## Training

1. What is `AskCondition` responsible for?
2. Which methods does `AskCondition` expose?
3. What does the test `aTriesRuleNeedsATryAndCountsEveryCountableKindUnlessItNamesSome` cover?

### Answers

1. When a rule in a pack's `human` block asks a person.
2. `kind`, `code`.
3. `aTriesRuleNeedsATryAndCountsEveryCountableKindUnlessItNamesSome` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AskConditionTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AskConditionTest.java) is the first test of `AskCondition`. It exercises the behavior named by that method: a tries rule needs a try and counts every countable kind unless it names some.
