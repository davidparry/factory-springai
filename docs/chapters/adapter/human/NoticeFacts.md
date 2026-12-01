# NoticeFacts

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/NoticeFacts.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/NoticeFacts.java).

## The type

The fixed facts every inbox sends, in one order: what is needed, the agent, step and work, the rule that fired, and the expiry, or what was decided. Each inbox escapes them for its own format.

Public surface:

- `NoticeFacts(String headline, List<Fact> facts, String link, String footer)`

## Training

1. What is `NoticeFacts` responsible for?
2. How is a `NoticeFacts` constructed?
3. Which project types use `NoticeFacts`?

### Answers

1. The fixed facts every inbox sends, in one order: what is needed, the agent, step and work, the rule that fired, and the expiry, or what was decided.
2. `NoticeFacts(String headline, List<Fact> facts, String link, String footer)`
3. [EmailInbox](EmailInbox.md), [SlackInbox](SlackInbox.md) and [TeamsInbox](TeamsInbox.md).
