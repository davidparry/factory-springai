# PubSubMessageQueue

Package `com.davidparry.factory.adapter.gcp`. Source: [backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/PubSubMessageQueue.java](../../../../backends/factory-gcp/src/main/java/com/davidparry/factory/adapter/gcp/PubSubMessageQueue.java).

## The type

The `MessageQueue` for run intake on Pub/Sub: a topic and a subscription to it, both named after the queue, which the constructor creates when they are missing. Sending publishes to the topic; receiving pulls from the subscription and acknowledges every message it returns. Google holds a pull open until a message arrives, so a pull that outlasts the request timeout reads as empty.

Public surface:

- `PubSubMessageQueue(GcpHttp http, String project, String name)`
- `void send(String body)`
- `List<String> receive(int max)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **JDK `java.net.http`.** The JDK's own HTTP client. GcpHttp sends every GCP REST call through one, on Google or on an emulator, with a 10-second connect timeout and a 30-second request timeout, so the Pub/Sub, Cloud Storage and Secret Manager adapters need no Google REST SDK. ProviderFailureClassifier reads its HttpTimeoutException as a timeout. PubSubMessageQueue does not import the JDK client. It uses GcpHttp, which holds the HttpClient.

## Training

1. What is `PubSubMessageQueue` responsible for?
2. Which methods does `PubSubMessageQueue` expose?
3. Which suite tests `PubSubMessageQueue`?

### Answers

1. The `MessageQueue` for run intake on Pub/Sub: a topic and a subscription to it, both named after the queue, which the constructor creates when they are missing.
2. `send`, `receive`.
3. [backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/PubSubMessageQueueIT.java](../../../../backends/factory-gcp/src/integration/java/com/davidparry/factory/adapter/gcp/PubSubMessageQueueIT.java) runs the 5 tests of [MessageQueueContract](../../contract/MessageQueueContract.md) against `PubSubMessageQueue`.
