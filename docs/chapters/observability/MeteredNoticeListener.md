# MeteredNoticeListener

Package `com.davidparry.factory.observability`. Source: [factory-core/src/main/java/com/davidparry/factory/observability/MeteredNoticeListener.java](../../../factory-core/src/main/java/com/davidparry/factory/observability/MeteredNoticeListener.java).

## The type

Counts each notice about a request on `AppMeters.HUMAN_NOTICE`, tagged with the inbox `type`, the `outcome`, `delivered` or `failed`, and the last attempt's `error`, such as `http-429` or `smtp-535`.

Public surface:

- `MeteredNoticeListener(MeterRegistry registry)`
- `void notice(String type, String outcome, String error)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. The `MeteredNoticeListener` constructor takes `MeterRegistry`.

## Training

1. What is `MeteredNoticeListener` responsible for?
2. Which methods does `MeteredNoticeListener` expose?
3. What does the test `eachNoticeIsCountedByInboxTypeOutcomeAndError` cover?

### Answers

1. Counts each notice about a request on `AppMeters.HUMAN_NOTICE`, tagged with the inbox `type`, the `outcome`, `delivered` or `failed`, and the last attempt's `error`, such as `http-429` or `smtp-535`.
2. `notice`.
3. `eachNoticeIsCountedByInboxTypeOutcomeAndError` in [factory-core/src/test/java/com/davidparry/factory/observability/MeteredNoticeListenerTest.java](../../../factory-core/src/test/java/com/davidparry/factory/observability/MeteredNoticeListenerTest.java) is the first test of `MeteredNoticeListener`. It exercises the behavior named by that method: each notice is counted by inbox type outcome and error. Other tests in that file: `requestsDecisionsAndTheWaitAreMeteredByKindRuleAndOutcome`.
