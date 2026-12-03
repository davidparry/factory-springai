# TeamsInbox

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/TeamsInbox.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/TeamsInbox.java).

## The type

A Teams chat or channel through a Workflows webhook, the "When a Teams webhook request is received" trigger, posting an Adaptive Card 1.5 with the facts and an `Action.OpenUrl` button. With an `entra` block the post carries the factory's client-credentials token, for a trigger set to "Specific users in my tenant", so the URL alone cannot post.

Public surface:

- `String name()`
- `String type()`
- `boolean hears(String event)`
- `Duration interval()`
- `Attempt send(HumanNotice notice, String delivery)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. TeamsInbox uses `ArrayNode` in this file.

## Training

1. What is `TeamsInbox` responsible for?
2. Which methods does `TeamsInbox` expose?
3. Which project types use `TeamsInbox`?

### Answers

1. A Teams chat or channel through a Workflows webhook, the "When a Teams webhook request is received" trigger, posting an Adaptive Card 1.5 with the facts and an `Action.OpenUrl` button.
2. `name`, `type`, `hears`, `interval`, `send`.
3. [Inboxes](Inboxes.md).
