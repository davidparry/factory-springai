# HumanLink

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/HumanLink.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/HumanLink.java).

## The type

A link issued for a request, in the `human-requests` slice. Each holder gets a link of its own, so a decision records whose link it came through. The links of a request's newest issue are its current ones; issuing again makes every older link stop working.

Public surface:

- `HumanLink(String request, String hash, long issuedAtMillis, String holder, int issue)`
- `static String inbox(String name)`: The holder of a link sent to the inbox `name`.
- `static String person(String name)`: The holder of a link the admin page showed `name`, and who an answer they post there is by.
- `String inboxName()`: The inbox this link was sent to; empty when it went to a person, or to nobody.

## Training

1. What is `HumanLink` responsible for?
2. Which methods does `HumanLink` expose?
3. What does the test `aLinkNeedsAnIssueTimeAndAnIssueThatIsNotNegative` cover?

### Answers

1. A link issued for a request, in the `human-requests` slice.
2. `inbox`, `person`, `inboxName`.
3. `aLinkNeedsAnIssueTimeAndAnIssueThatIsNotNegative` in [factory-core/src/test/java/com/davidparry/factory/domain/run/HumanLinkTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/HumanLinkTest.java) is the first test of `HumanLink`. It exercises the behavior named by that method: a link needs an issue time and an issue that is not negative. Other tests in that file: `aLinkNamesTheInboxItWasSentToAndNoneWhenAPersonOrNobodyHoldsIt`.
