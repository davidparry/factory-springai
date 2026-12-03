# WebhookInbox

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/WebhookInbox.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/WebhookInbox.java).

## The type

Any bus, relay or notification service that takes a webhook: a CloudEvents 1.0 JSON event, `com.davidparry.factory.human.request.opened` or `.decided`, signed per Standard Webhooks with `webhook-id`, the same on every attempt, `webhook-timestamp` and `webhook-signature`. A signing secret written `whsec_<base64>` is decoded; any other is used as its UTF-8 bytes.

Public surface:

- `String name()`
- `String type()`
- `boolean hears(String event)`
- `Attempt send(HumanNotice notice, String delivery)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: the objects a context holds, intake messages, status notices and board events, DICE propositions in every store, a person's answers, and the summary a finished run is archived as. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a stored context is read as a tree first, so each object's type name is checked before it is bound. WebhookInbox uses `JsonNodeFactory` in this file.

## Training

1. What is `WebhookInbox` responsible for?
2. Which methods does `WebhookInbox` expose?
3. Which project types use `WebhookInbox`?

### Answers

1. Any bus, relay or notification service that takes a webhook: a CloudEvents 1.0 JSON event, `com.davidparry.factory.human.request.opened` or `.decided`, signed per Standard Webhooks with `webhook-id`, the same on every attempt, `webhook-timestamp` and `webhook-signature`.
2. `name`, `type`, `hears`, `send`.
3. [Inboxes](Inboxes.md).
