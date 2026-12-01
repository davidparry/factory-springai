# NoticeListener

Package `com.davidparry.factory.adapter.human`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/human/NoticeListener.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/human/NoticeListener.java).

## The type

Hears how each notice about a request went, for the notice meter.

Annotations: `@FunctionalInterface`.

Public surface:

- `void notice(String type, String outcome, String error)`
- `static NoticeListener none()`

Implemented by [MeteredNoticeListener](../../observability/MeteredNoticeListener.md).

## Training

1. What is `NoticeListener` responsible for?
2. Which methods does `NoticeListener` expose?
3. What does the test `theListenerThatHearsNothingTakesEveryResult` cover?

### Answers

1. Hears how each notice about a request went, for the notice meter.
2. `notice`, `none`.
3. `theListenerThatHearsNothingTakesEveryResult` in [factory-core/src/test/java/com/davidparry/factory/adapter/human/NoticeListenerTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/human/NoticeListenerTest.java) is the first test of `NoticeListener`. It exercises the behavior named by that method: the listener that hears nothing takes every result.
