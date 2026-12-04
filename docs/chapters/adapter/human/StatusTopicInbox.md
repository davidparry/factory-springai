# StatusTopicInbox

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/StatusTopicInbox.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/StatusTopicInbox.java).

## The type

The status topic the factory already publishes to: naming this inbox adds the link to the run's waiting notice on Kafka, SNS or Pub/Sub. `PassEvents` publishes that notice when the run waits, so sending here has nothing left to do.

Public surface:

- `String name()`
- `String type()`
- `boolean hears(String event)`
- `Attempt send(HumanNotice notice, String delivery)`

## Training

1. What is `StatusTopicInbox` responsible for?
2. Which methods does `StatusTopicInbox` expose?
3. Which project types use `StatusTopicInbox`?

### Answers

1. The status topic the factory already publishes to: naming this inbox adds the link to the run's waiting notice on Kafka, SNS or Pub/Sub.
2. `name`, `type`, `hears`, `send`.
3. [InboxNotifier](InboxNotifier.md) and [Inboxes](Inboxes.md).
