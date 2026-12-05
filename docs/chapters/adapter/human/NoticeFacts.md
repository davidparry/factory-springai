# NoticeFacts

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/NoticeFacts.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/NoticeFacts.java).

## The type

The fixed facts every inbox sends, in one order: what is needed, the agent, step and work, the rule that fired, and the expiry, or what was decided. Each inbox escapes them for its own format.

Public surface:

- `NoticeFacts(String headline, List<Fact> facts, String link, String footer)`

## Training

1. What is `NoticeFacts` responsible for?
2. How is a `NoticeFacts` constructed?
3. What does the test `aRequestForAReviewOrForADecisionSaysWhichIsNeeded` cover?

### Answers

1. The fixed facts every inbox sends, in one order: what is needed, the agent, step and work, the rule that fired, and the expiry, or what was decided.
2. `NoticeFacts(String headline, List<Fact> facts, String link, String footer)`
3. `aRequestForAReviewOrForADecisionSaysWhichIsNeeded` in [factory-core/src/test/java/com/davidparry/factory/adapter/human/NoticeFactsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/human/NoticeFactsTest.java) is the first test of `NoticeFacts`. It exercises the behavior named by that method: a request for a review or for a decision says which is needed.
