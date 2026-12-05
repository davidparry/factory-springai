# RetryPolicy

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/RetryPolicy.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/RetryPolicy.java).

## The type

How often each class of failure is retried, and what bounds a step overall.

Public surface:

- `RetryPolicy(int transientRetries, int conflictRetries, int semanticRetries, int maxConsecutiveFailures, Duration initialBackoff, double multiplier, Duration maxBackoff, Duration stepDeadline)`
- `static RetryPolicy defaults()`: Two transient and two conflict retries, one semantic retry, escalation after three failures in a row, backoff from 1 second doubling up to 8 seconds, and a 5-minute step deadline.

## Training

1. What is `RetryPolicy` responsible for?
2. Which methods does `RetryPolicy` expose?
3. What does the test `countsCannotBeNegativeAndOneFailureIsAllowedBeforeEscalating` cover?

### Answers

1. How often each class of failure is retried, and what bounds a step overall.
2. `defaults`.
3. `countsCannotBeNegativeAndOneFailureIsAllowedBeforeEscalating` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/RetryPolicyTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/RetryPolicyTest.java) is the first test of `RetryPolicy`. It exercises the behavior named by that method: counts cannot be negative and one failure is allowed before escalating. Other tests in that file: `backoffNeverShrinksAndTheDeadlineIsPositive`, `eachRetryCountTheLongestBackoffAndTheDeadlineAreCheckedOnTheirOwn`, `aFatalFailureIsNeverRetriedOrWaitedFor`.
