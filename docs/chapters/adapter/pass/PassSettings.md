# PassSettings

Package `com.davidparry.factory.adapter.pass`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/pass/PassSettings.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/pass/PassSettings.java).

## The type

The limits of one run that its steps check themselves; Embabel's budget enforces the rest.

Public surface:

- `PassSettings(int maxTries, int maxClarificationRounds, Duration maxDuration)`
- `PassSettings DEFAULTS = new PassSettings(3, 3, Duration.ofMinutes(30))`

## Training

1. What is `PassSettings` responsible for?
2. How is a `PassSettings` constructed?
3. What does the test `theDefaultsGiveThreeTriesThreeRoundsAndHalfAnHour` cover?

### Answers

1. The limits of one run that its steps check themselves; Embabel's budget enforces the rest.
2. `PassSettings(int maxTries, int maxClarificationRounds, Duration maxDuration)`
3. `theDefaultsGiveThreeTriesThreeRoundsAndHalfAnHour` in [factory-core/src/test/java/com/davidparry/factory/adapter/pass/PassSettingsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/pass/PassSettingsTest.java) is the first test of `PassSettings`. It exercises the behavior named by that method: the defaults give three tries three rounds and half an hour. Other tests in that file: `aRunNeedsATryARoundAndAPositiveDuration`.
