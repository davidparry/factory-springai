# HumanRules

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/HumanRules.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/HumanRules.java).

## The type

A pack's `human` block: the rules that ask a person, in the order they are checked, who hears about a request, how long it stays open, and how often a person may send one step back. A pack without the block has no rules and never asks.

Public surface:

- `HumanRules(List<AskRule> ask, List<String> inboxes, Duration expires, int maxReruns)`
- `CheckId CHECK = new CheckId("human-rules")`: The check a pack with at least one rule has bound, by the id a rule names it with.
- `Duration DEFAULT_EXPIRES = Duration.ofHours(72)`
- `int DEFAULT_MAX_RERUNS = 2`
- `static HumanRules none()`: No rules: the agent never asks.
- `boolean isEmpty()`
- `List<AskRule> review()`: The rules checked after a successful try, in pack order.
- `Optional<AskRule> confirm()`: The `confirm` rule, which asks before design, if the pack has one.
- `Optional<AskRule> failed()`: The `failed` rule, if the pack has one.
- `List<TryLimit> tryLimits()`: Each `tries` rule as the step's own try limit, in pack order.
- `AskRule rule(int position)`: The rule at `position`, from 1.
- `List<String> inboxesFor(AskRule rule)`: The inbox names `rule` tells: its own list, else the pack's.

## Training

1. What is `HumanRules` responsible for?
2. Which methods does `HumanRules` expose?
3. What does the test `rulesLeftOutAreEmptyAndAnExpiryLeftOutIsTheDefault` cover?

### Answers

1. A pack's `human` block: the rules that ask a person, in the order they are checked, who hears about a request, how long it stays open, and how often a person may send one step back.
2. `none`, `isEmpty`, `review`, `confirm`, `failed`, `tryLimits`, `rule`, `inboxesFor`.
3. `rulesLeftOutAreEmptyAndAnExpiryLeftOutIsTheDefault` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/HumanRulesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/HumanRulesTest.java) is the first test of `HumanRules`. It exercises the behavior named by that method: rules left out are empty and an expiry left out is the default. Other tests in that file: `rulesNeedAPositiveExpiryRerunsOfZeroOrMoreAndNumbersInOrder`, `aRuleIsFoundByItsPositionFromOne`.
