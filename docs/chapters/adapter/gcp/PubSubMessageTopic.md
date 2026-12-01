# PubSubMessageTopic

Package `com.davidparry.factory.adapter.gcp`. Source: [backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/PubSubMessageTopic.java](../../../../backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/PubSubMessageTopic.java).

## The type

The `MessageTopic` for run status notices on Pub/Sub. The constructor creates the topic when it is missing, and each publish sends one body as one message.

Public surface:

- `PubSubMessageTopic(GcpHttp http, String project, String name)`
- `void publish(String body)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDK `java.net.http`.** The JDK's own HTTP client. GcpHttp sends every GCP REST call through one, on Google or on an emulator, with a 10-second connect timeout and a 30-second request timeout, so the Pub/Sub, Cloud Storage and Secret Manager adapters need no Google REST SDK. ProviderFailureClassifier reads its HttpTimeoutException as a timeout. PubSubMessageTopic does not import the JDK client. It uses GcpHttp, which holds the HttpClient.

## Training

1. What is `PubSubMessageTopic` responsible for?
2. Which methods does `PubSubMessageTopic` expose?
3. Which suite tests `PubSubMessageTopic`?

### Answers

1. The `MessageTopic` for run status notices on Pub/Sub.
2. `publish`.
3. [backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/PubSubMessageTopicIT.java](../../../../backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/PubSubMessageTopicIT.java) runs the 3 tests of [MessageTopicContract](../../contract/MessageTopicContract.md) against `PubSubMessageTopic`.
