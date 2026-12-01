# AskRule

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/AskRule.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/AskRule.java).

## The type

One rule of a pack's `human` block: when it asks a person, what the request shows and accepts, and who hears about it.

Public surface:

- `AskRule(int position, AskCondition when, HumanPage page, List<String> inboxes)`
- `AskKind kind()`

## Training

1. What is `AskRule` responsible for?
2. Which methods does `AskRule` expose?
3. What does the test `rulesAreNumberedFromOneAndTellThePacksInboxesUnlessTheyNameTheirOwn` cover?

### Answers

1. One rule of a pack's `human` block: when it asks a person, what the request shows and accepts, and who hears about it.
2. `kind`.
3. `rulesAreNumberedFromOneAndTellThePacksInboxesUnlessTheyNameTheirOwn` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/AskRuleTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/AskRuleTest.java) is the first test of `AskRule`. It exercises the behavior named by that method: rules are numbered from one and tell the packs inboxes unless they name their own. Other tests in that file: `aRuleOffersOnlyItsSidesOutcomesAndAWayForwardBesidesReject`.
