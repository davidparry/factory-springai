# HumanRequest

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/HumanRequest.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/HumanRequest.java).

## The type

One entry of the `human-requests` slice: what the run asked a person, copied from the rule that fired so editing the pack does not change an open request. Times are epoch millis because board payloads stay free of java.time. The link's token is never stored; its hash is, in a `HumanLink` entry beside this one.

Public surface:

- `HumanRequest(String id, String agent, String step, String kind, String rule, int position, String reason, int tries, long attempt, String title, String contentHtml, String schema, String ui, List<String> outcomes, List<String> inboxes, long openedAtMillis, long expiresAtMillis)`
- `boolean review()`: Whether the request is a review of a successful try.
- `String waitingReason()`: The reason a waiting run records while this request is open.
- `String toString()`: Leaves the page and the schema out: the page can quote a model's output.

## Training

1. What is `HumanRequest` responsible for?
2. Which methods does `HumanRequest` expose?
3. What does the test `aFailureRequestWaitsForADecisionAndFillsTheTextItWasNotGiven` cover?

### Answers

1. One entry of the `human-requests` slice: what the run asked a person, copied from the rule that fired so editing the pack does not change an open request.
2. `review`, `waitingReason`, `toString`.
3. `aFailureRequestWaitsForADecisionAndFillsTheTextItWasNotGiven` in [factory-core/src/test/java/com/davidparry/factory/domain/run/HumanRequestTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/HumanRequestTest.java) is the first test of `HumanRequest`. It exercises the behavior named by that method: a failure request waits for a decision and fills the text it was not given. Other tests in that file: `aRequestOffersAnOutcomeAndExpiresAfterItOpens`.
