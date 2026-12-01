# InboxSettings

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/InboxSettings.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/InboxSettings.java).

## The type

How one named inbox is reached in this environment. Every secret is named, not written: its value comes from the deployment's secret source.

Public surface:

- `InboxSettings(String type, String urlSecret, String signingSecret, Entra entra, String transport, String from, List<String> to, List<String> events, String graphUrl)`

Nested record `InboxSettings.Entra`: An Entra app's client credentials.

- `Entra(String tenantId, String clientId, String clientSecret, String authority)`

## Training

1. What is `InboxSettings` responsible for?
2. How is a `InboxSettings` constructed?
3. Which project types use `InboxSettings`?

### Answers

1. How one named inbox is reached in this environment.
2. `InboxSettings(String type, String urlSecret, String signingSecret, Entra entra, String transport, String from, List<String> to, List<String> events, String graphUrl)`
3. [HitlProperties](../../config/HitlProperties.md) and [Inboxes](Inboxes.md).
