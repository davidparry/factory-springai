# HumanDecision

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/HumanDecision.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/HumanDecision.java).

## The type

One entry of the `human-decisions` slice, written as `Producer.human()`: what a person decided on a request, and who it came through.

Public surface:

- `HumanDecision(String request, String step, String outcome, String note, String answer, long decidedAtMillis, String idempotencyKey, String fingerprint, String by)`
- `String toString()`: Leaves the note and answer out: they are a person's free text.

## Training

1. What is `HumanDecision` responsible for?
2. Which methods does `HumanDecision` expose?
3. What does the test `aDecisionFillsTheTextItWasNotGivenAndNeedsATime` cover?

### Answers

1. One entry of the `human-decisions` slice, written as `Producer.human()`: what a person decided on a request, and who it came through.
2. `toString`.
3. `aDecisionFillsTheTextItWasNotGivenAndNeedsATime` in [factory-core/src/test/java/com/davidparry/factory/domain/run/HumanDecisionTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/HumanDecisionTest.java) is the first test of `HumanDecision`. It exercises the behavior named by that method: a decision fills the text it was not given and needs a time. Other tests in that file: `aDecisionsStringNamesWhoItCameThroughAndLeavesOutThePersonsWords`.
