# TopicRunNotice

Package `com.davidparry.factory.adapter.messages`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/messages/TopicRunNotice.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/messages/TopicRunNotice.java).

## The type

The `RunNotice` used when the messages backend is not `local`: each status notice is published to one `MessageTopic` as its `NoticeCodec` JSON.

Public surface:

- `TopicRunNotice(MessageTopic topic, NoticeCodec codec)`
- `void publish(StatusNotice notice)`

## Training

1. What is `TopicRunNotice` responsible for?
2. Which methods does `TopicRunNotice` expose?
3. What does the test `aNoticeIsPublishedAsItsWorkStatusAndReason` cover?

### Answers

1. The `RunNotice` used when the messages backend is not `local`: each status notice is published to one `MessageTopic` as its `NoticeCodec` JSON.
2. `publish`.
3. `aNoticeIsPublishedAsItsWorkStatusAndReason` in [factory-core/src/test/java/com/davidparry/factory/adapter/messages/TopicRunNoticeTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/messages/TopicRunNoticeTest.java) is the first test of `TopicRunNotice`. It exercises the behavior named by that method: a notice is published as its work status and reason. Other tests in that file: `aBodyThatIsNotANoticeCannotBeRead`.
