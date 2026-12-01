# MeteredModelLimitsListener

Package `com.davidparry.factory.observability`. Source: [factory-core/src/main/java/com/davidparry/factory/observability/MeteredModelLimitsListener.java](../../../factory-core/src/main/java/com/davidparry/factory/observability/MeteredModelLimitsListener.java).

## The type

Counts profile mismatches as guardrail violations with rule `model-limits`. The model id is a tag because the allow-list keeps it bounded; the check runs outside any step.

Public surface:

- `MeteredModelLimitsListener(MeterRegistry registry)`
- `void mismatch(ModelRole role, String model, boolean disabled)`

## Libraries in this chapter

These types belong to a library. The same explanation is repeated in every chapter that calls them.

- **Micrometer.** MeterRegistry, Counter, Timer, DistributionSummary, and Observation. AppMeters names the factory's own meters and the only tag keys they may carry, and the Prometheus registry publishes them. Spring AI's chat client observations go through the same ObservationRegistry under Spring AI's own names. The `MeteredModelLimitsListener` constructor takes `MeterRegistry`.

## Training

1. What is `MeteredModelLimitsListener` responsible for?
2. Which methods does `MeteredModelLimitsListener` expose?
3. What does the test `countsMismatchesAsModelLimitViolations` cover?

### Answers

1. Counts profile mismatches as guardrail violations with rule `model-limits`.
2. `mismatch`.
3. `countsMismatchesAsModelLimitViolations` in [factory-core/src/test/java/com/davidparry/factory/observability/MeteredModelLimitsListenerTest.java](../../../factory-core/src/test/java/com/davidparry/factory/observability/MeteredModelLimitsListenerTest.java) is the first test of `MeteredModelLimitsListener`. It exercises the behavior named by that method: counts mismatches as model limit violations.
