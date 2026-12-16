# CanarySettings

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/CanarySettings.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/CanarySettings.java).

## The type

How much `ReadinessCanary` may do and when it looks.

Public surface:

- `CanarySettings(long dailyTokens, Duration coolDown, Duration idleAfter, int spike, Duration spikeWindow, Duration poll)`
- `static CanarySettings defaults()`

## Training

1. What is `CanarySettings` responsible for?
2. Which methods does `CanarySettings` expose?
3. What does the test `theDefaultsSpendAHundredThousandTokensADayAndLookEveryMinute` cover?

### Answers

1. How much `ReadinessCanary` may do and when it looks.
2. `defaults`.
3. `theDefaultsSpendAHundredThousandTokensADayAndLookEveryMinute` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/CanarySettingsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/CanarySettingsTest.java) is the first test of `CanarySettings`. It exercises the behavior named by that method: the defaults spend a hundred thousand tokens a day and look every minute. Other tests in that file: `everyLimitIsPositive`.
