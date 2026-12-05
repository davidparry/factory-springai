# SlackInbox

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/SlackInbox.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/SlackInbox.java).

## The type

A Slack channel's incoming webhook. The message has a text fallback, a header, the facts as fields, a button with the link, and a line saying anyone in the channel can use it; link unfurling is off. The Slack app keeps Interactivity off, so the button only opens the link. The webhook URL is the secret, and it is never logged.

Public surface:

- `String name()`
- `String type()`
- `boolean hears(String event)`
- `Duration interval()`
- `Attempt send(HumanNotice notice, String delivery)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. SlackInbox uses `ArrayNode` in this file.

## Training

1. What is `SlackInbox` responsible for?
2. Which methods does `SlackInbox` expose?
3. Which project types use `SlackInbox`?

### Answers

1. A Slack channel's incoming webhook.
2. `name`, `type`, `hears`, `interval`, `send`.
3. [Inboxes](Inboxes.md).
