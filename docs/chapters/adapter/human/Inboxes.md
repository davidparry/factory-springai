# Inboxes

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/Inboxes.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/Inboxes.java).

## The type

Builds the inboxes `factory.hitl.inboxes` names, checked at startup: a known type and events, every URL on https, a Slack URL on `hooks.slack.com`, every named secret resolving, and a complete `entra` block wherever one is given. A loopback address may use http, for a test double or a laptop. A refusal names the inbox and the setting, never a secret's value.

Public surface:

- `static Map<String, Inbox> build(Map<String, InboxSettings> settings, SecretSource secrets, JavaMailSender mail, HttpClient client, Clock clock, MemoryInbox.Deliveries memory)`: The inboxes in `settings`, by name.
- `static URI secure(String where, String url)`: `url` checked: https, or http on a loopback address.
- `static HttpClient client()`: A JDK client for the inboxes, which follows no redirects.

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDK `java.net.http`.** The JDK's own HTTP client. GcpHttp sends every GCP REST call through one, on Google or on an emulator, with a 10-second connect timeout and a 30-second request timeout, so the Pub/Sub, Cloud Storage and Secret Manager adapters need no Google REST SDK. ProviderFailureClassifier reads its HttpTimeoutException as a timeout. `Inboxes.build` uses `HttpClient`.
- **Spring Framework.** Beans and their wiring, lifecycle callbacks such as SmartLifecycle, the environment, resources, conversion, transactions, and the RestClient that Spring AI's Ollama client sends its calls through. The factory uses these to wire adapters and to read HTTP failures. The domain does not import them. `Inboxes.build` uses `JavaMailSender`.

## Training

1. What is `Inboxes` responsible for?
2. Which methods does `Inboxes` expose?
3. What does the test `everyTypeIsBuiltFromItsSettings` cover?

### Answers

1. Builds the inboxes `factory.hitl.inboxes` names, checked at startup: a known type and events, every URL on https, a Slack URL on `hooks.slack.com`, every named secret resolving, and a complete `entra` block wherever one is given.
2. `build`, `secure`, `client`.
3. `everyTypeIsBuiltFromItsSettings` in [factory-core/src/test/java/com/davidparry/factory/adapter/human/InboxesTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/human/InboxesTest.java) is the first test of `Inboxes`. It exercises the behavior named by that method: every type is built from its settings. Other tests in that file: `aTypeOrEventNobodyKnowsIsRefused`, `addressesAreHttpsAndSlackIsSlack`, `theStatusTopicMayNameOpened`, `aTeamsInboxWithoutAnEntraBlockPostsWithoutAToken`, `everySecretIsNamedAndResolvesAndNoValueIsShown`, `anEntraBlockIsCompleteAndGraphNeedsOne`, `anEmailInboxNeedsAFromAToAndATransport`.
