# AskKind

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AskKind.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AskKind.java).

## The type

Which side of a step a rule asks on: a review of a successful try, or a decision on a failure that would otherwise retry or end the run. Each side has its own outcomes.

Public surface:

- `REVIEW`: After a successful try: approve, needs-info or reject.
- `FAILURE`: After a failure: proceed, needs-info or reject.
- `List<HumanOutcome> outcomes()`: The outcomes a request on this side may offer, which are also its default.
- `String code()`: `review` or `failure`.

## Training

1. What is `AskKind` responsible for?
2. Which methods does `AskKind` expose?
3. Which project types use `AskKind`?

### Answers

1. Which side of a step a rule asks on: a review of a successful try, or a decision on a failure that would otherwise retry or end the run.
2. `outcomes`, `code`.
3. [AskCondition](AskCondition.md), [AskRule](AskRule.md), [HumanBlock](../../adapter/pass/HumanBlock.md), [HumanRequests](../../adapter/pass/HumanRequests.md) and [HumanRules](HumanRules.md).
