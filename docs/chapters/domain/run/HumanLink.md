# HumanLink

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/HumanLink.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/HumanLink.java).

## The type

A link issued for a request, kept on the run's blackboard beside the `HumanRequest`. The newest link of a request is its current one; issuing another makes the older ones stop working.

Public surface:

- `HumanLink(String request, String hash, long issuedAtMillis)`

## Training

1. What is `HumanLink` responsible for?
2. How is a `HumanLink` constructed?
3. What does the test `aLinkNeedsAnIssueTime` cover?

### Answers

1. A link issued for a request, kept on the run's blackboard beside the `HumanRequest`.
2. `HumanLink(String request, String hash, long issuedAtMillis)`
3. `aLinkNeedsAnIssueTime` in [factory-core/src/test/java/com/davidparry/factory/domain/run/HumanLinkTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/HumanLinkTest.java) is the first test of `HumanLink`. It exercises the behavior named by that method: a link needs an issue time.
