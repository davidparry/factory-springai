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

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. TeamsInbox uses `ArrayNode` in this file.

## Training

1. What is `TeamsInbox` responsible for?
2. Which methods does `TeamsInbox` expose?
3. Which project types use `TeamsInbox`?

### Answers

1. A Teams chat or channel through a Workflows webhook, the "When a Teams webhook request is received" trigger, posting an Adaptive Card 1.5 with the facts and an `Action.OpenUrl` button.
2. `name`, `type`, `hears`, `interval`, `send`.
3. [Inboxes](Inboxes.md).
