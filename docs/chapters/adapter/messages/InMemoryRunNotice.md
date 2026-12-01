# InMemoryRunNotice

Package `com.davidparry.factory.adapter.messages`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/messages/InMemoryRunNotice.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/messages/InMemoryRunNotice.java).

## The type

The local `RunNotice`: each status notice is kept in this process, in the order published, and `published()` returns them all; nothing outside the process hears of them.

Public surface:

- `void publish(StatusNotice notice)`
- `List<StatusNotice> published()`

## Training

1. What is `InMemoryRunNotice` responsible for?
2. Which methods does `InMemoryRunNotice` expose?
3. What does the test `publishKeepsTheNotice` cover?

### Answers

1. The local `RunNotice`: each status notice is kept in this process, in the order published, and `published()` returns them all; nothing outside the process hears of them.
2. `publish`, `published`.
3. `publishKeepsTheNotice` in [factory-core/src/test/java/com/davidparry/factory/adapter/messages/InMemoryRunNoticeTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/messages/InMemoryRunNoticeTest.java) is the first test of `InMemoryRunNotice`. It exercises the behavior named by that method: publish keeps the notice.
