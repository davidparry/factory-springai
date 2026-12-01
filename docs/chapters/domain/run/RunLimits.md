# RunLimits

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunLimits.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunLimits.java).

## The type

What a run may use before it is stopped: distinct steps, tokens over every attempt, wall time from its first start, and readiness rounds before it escalates. It also names the board slices copied into the run's memory contexts when it completes.

Public surface:

- `RunLimits(int maxSteps, long maxTokens, Duration maxDuration, int maxClarificationRounds, List<String> promoteSlices)`
- `static RunLimits defaults()`: The limits any `factory.runs` setting left out falls back to: 16 steps, 600_000 tokens, 30 minutes, 3 clarification rounds, and `prior-qa` promoted to the run's contexts.

## Training

1. What is `RunLimits` responsible for?
2. Which methods does `RunLimits` expose?
3. What does the test `aRunIsAllowedAtLeastOneStepTokenAndRound` cover?

### Answers

1. What a run may use before it is stopped: distinct steps, tokens over every attempt, wall time from its first start, and readiness rounds before it escalates.
2. `defaults`.
3. `aRunIsAllowedAtLeastOneStepTokenAndRound` in [factory-core/src/test/java/com/davidparry/factory/domain/run/RunLimitsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/RunLimitsTest.java) is the first test of `RunLimits`. It exercises the behavior named by that method: a run is allowed at least one step token and round. Other tests in that file: `aRunNeedsTimeToRun`, `noSlicesToPromoteMeansNone`.
