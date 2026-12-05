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

- **Jackson.** Jackson 3's JsonMapper reads and writes the factory's JSON: board payloads, intake messages, status notices and board events, the Redis store's documents, the JDBC store's proposition sources, and model replies. Its YAMLMapper writes and reads the properties at the top of each Obsidian note. Records bind through their canonical constructors; a body that is checked or edited in place, such as a reply against its schema or an Ollama request, is read as a tree. Its annotations, such as @JsonInclude on a status notice and @JsonIgnoreProperties on an intake event, keep the com.fasterxml.jackson.annotation package Jackson 3 shares with Jackson 2. WebhookInbox uses `JsonNodeFactory` in this file.

## Training

1. What is `WebhookInbox` responsible for?
2. Which methods does `WebhookInbox` expose?
3. What does the test `aSignatureIsTheBase64HmacSha256OfIdTimestampAndBody` cover?

### Answers

1. Any bus, relay or notification service that takes a webhook: a CloudEvents 1.0 JSON event, `com.davidparry.factory.human.request.opened` or `.decided`, signed per Standard Webhooks with `webhook-id`, the same on every attempt, `webhook-timestamp` and `webhook-signature`.
2. `name`, `type`, `hears`, `send`.
3. `aSignatureIsTheBase64HmacSha256OfIdTimestampAndBody` in [factory-core/src/test/java/com/davidparry/factory/adapter/human/WebhookInboxTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/human/WebhookInboxTest.java) is the first test of `WebhookInbox`. It exercises the behavior named by that method: a signature is the base 64 hmac sha 256 of id timestamp and body. Other tests in that file: `anAlgorithmThisJvmLacksIsAnIllegalState`.
