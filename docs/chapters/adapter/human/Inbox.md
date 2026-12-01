# Inbox

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/Inbox.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/Inbox.java).

## The type

One named place a notice about a request goes: a Slack channel, a Teams chat, a mailbox, a webhook, the status topic, or this process's memory.

Public surface:

- `Set<String> DEFAULT_EVENTS = Set.of("opened")`: The events an inbox hears when its configuration names none.
- `String name()`: The name packs and `factory.hitl.default-inboxes` refer to it by.
- `String type()`: `slack`, `teams`, `email`, `webhook`, `status-topic` or `memory`.
- `boolean hears(String event)`: Whether it is told about `event`: `opened` or `decided`.
- `Attempt send(HumanNotice notice, String delivery)`: Sends `notice` once.
- `default Duration interval()`: The least time between two sends to it, which keeps it under its service's rate.

Nested interface `Inbox.Attempt`: How one attempt went.

Nested record `Attempt.Sent`:

- `Sent()`

Nested record `Attempt.Retry`: Worth trying again.

- `Retry(String error, Duration after)`

Nested record `Attempt.Permanent`: Not worth trying again, such as an unknown channel or a refused credential.

- `Permanent(String error)`

Implemented by [EmailInbox](EmailInbox.md), [MemoryInbox](MemoryInbox.md), [SlackInbox](SlackInbox.md), [StatusTopicInbox](StatusTopicInbox.md), [TeamsInbox](TeamsInbox.md) and [WebhookInbox](WebhookInbox.md).

## Training

1. What is `Inbox` responsible for?
2. Which methods does `Inbox` expose?
3. Which classes implement `Inbox`?

### Answers

1. One named place a notice about a request goes: a Slack channel, a Teams chat, a mailbox, a webhook, the status topic, or this process's memory.
2. `name`, `type`, `hears`, `send`, `interval`.
3. `EmailInbox`, `MemoryInbox`, `SlackInbox`, `StatusTopicInbox`, `TeamsInbox`, `WebhookInbox`.
