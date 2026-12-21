# RunLimits

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RunLimits.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RunLimits.java).

## The type

What a run may use before it is stopped: distinct steps, tokens over every attempt, wall time from its first start, readiness rounds before it escalates, and design review and architecture review rounds before a person decides. It also caps the questions a run waiting for answers asks in one round, and names the board slices copied into the run's memory contexts when it completes.

Public surface:

- `RunLimits(int maxSteps, long maxTokens, Duration maxDuration, int maxClarificationRounds, int maxQuestions, List<String> promoteSlices, int maxReviewRounds, int maxDesignReviewRounds)`
- `int REVIEW_ROUNDS = 2`: The architecture review rounds a run gets when its limits leave them out: one send-back.
- `int DESIGN_REVIEW_ROUNDS = 2`: The design review rounds a run gets when its limits leave them out: one send-back.
- `RunLimits(int maxSteps, long maxTokens, Duration maxDuration, int maxClarificationRounds, int maxQuestions, List<String> promoteSlices, int maxReviewRounds)`: The same limits with design review rounds.
- `RunLimits(int maxSteps, long maxTokens, Duration maxDuration, int maxClarificationRounds, int maxQuestions, List<String> promoteSlices)`: The same limits with architecture review and design review rounds.
- `static RunLimits defaults()`: The limits any `factory.runs` setting left out falls back to: 25 steps, 600_000 tokens, 30 minutes, 3 clarification rounds, 5 questions a round, `prior-qa` promoted to the run's contexts, 2 architecture review rounds and 2 design review rounds.

## Training

1. What is `RunLimits` responsible for?
2. Which methods does `RunLimits` expose?
3. What does the test `aRunIsAllowedAtLeastOneStepTokenRoundAndQuestion` cover?

### Answers

1. What a run may use before it is stopped: distinct steps, tokens over every attempt, wall time from its first start, readiness rounds before it escalates, and design review and architecture review rounds before a person decides.
2. `defaults`.
3. `aRunIsAllowedAtLeastOneStepTokenRoundAndQuestion` in [factory-core/src/test/java/com/davidparry/factory/domain/run/RunLimitsTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/RunLimitsTest.java) is the first test of `RunLimits`. It exercises the behavior named by that method: a run is allowed at least one step token round and question. Other tests in that file: `aRunNeedsTimeToRun`, `noSlicesToPromoteMeansNone`, `aWaitingRunAsksFiveQuestionsARoundByDefault`, `aRunGetsTwoReviewRoundsUnlessItsLimitsSayOtherwise`, `aRunGetsTwoDesignReviewRoundsUnlessItsLimitsSayOtherwise`, `theDefaultStepsCoverTheLongestRouteWithRoomToSpare`.
