# LongTermSettings

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/LongTermSettings.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/LongTermSettings.java).

## The type

How propositions are admitted, weighted, searched, retired and folded together.

Public surface:

- `LongTermSettings(double admissionFloor, double staleBelow, double decisionDecay, double answerImportance, double decisionImportance, int searchLimit, double similarQuestion, int consolidateAfter)`
- `static LongTermSettings defaults()`: The value of each setting that `factory.memory.long-term` leaves out.

## Training

1. What is `LongTermSettings` responsible for?
2. Which methods does `LongTermSettings` expose?
3. What does the test `sharesLieBetweenZeroAndOne` cover?

### Answers

1. How propositions are admitted, weighted, searched, retired and folded together.
2. `defaults`.
3. `sharesLieBetweenZeroAndOne` in [factory-core/src/test/java/com/davidparry/factory/domain/longterm/LongTermSettingsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/longterm/LongTermSettingsTest.java) is the first test of `LongTermSettings`. It exercises the behavior named by that method: shares lie between zero and one. Other tests in that file: `decaySearchesAndConsolidationNeedSensibleValues`.
