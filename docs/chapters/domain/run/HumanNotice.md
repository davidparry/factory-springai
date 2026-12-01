# HumanNotice

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/HumanNotice.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/HumanNotice.java).

## The type

The fixed facts a notice about a request carries: what is needed, where, the rule that fired, the expiry and, when it opened, the link. Model output, requirements and answers stay behind the link.

Public surface:

- `HumanNotice(WorkId work, String request, String kind, String agent, String step, String rule, String title, long expiresAtMillis, WorkId linkWork, String link, String outcome, List<String> inboxes)`
- `String event()`: `opened` or `decided`.
- `String toString()`: Leaves the link out: it is a capability.

## Training

1. What is `HumanNotice` responsible for?
2. Which methods does `HumanNotice` expose?
3. What does the test `aNoticeWithoutAnOutcomeIsOpenedAndItsStringLeavesOutTheLink` cover?

### Answers

1. The fixed facts a notice about a request carries: what is needed, where, the rule that fired, the expiry and, when it opened, the link.
2. `event`, `toString`.
3. `aNoticeWithoutAnOutcomeIsOpenedAndItsStringLeavesOutTheLink` in [factory-core/src/test/java/com/davidparry/factory/domain/run/HumanNoticeTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/HumanNoticeTest.java) is the first test of `HumanNotice`. It exercises the behavior named by that method: a notice without an outcome is opened and its string leaves out the link. Other tests in that file: `aNoticeWithAnOutcomeIsDecidedAndCarriesNoLink`.
