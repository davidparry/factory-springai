# ReadinessThenDesign

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/ReadinessThenDesign.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/ReadinessThenDesign.java).

## The type

The factory's `RunPolicy`: has the readiness agent judge the requirements, waits for answers while they need clarification, then runs the design steps and traceability. Every step works from the requirements on the board, and the task plan and traceability also from the component draft their answers are checked against. A clarification round is a wait for a prior-qa entry newer than the verdict, not an agent step.

Public surface:

- `NextStep next(RunBoard board, RunLimits limits)`

## Training

1. What is `ReadinessThenDesign` responsible for?
2. Which methods does `ReadinessThenDesign` expose?
3. What does the test `withoutRequirementsTheRunEscalates` cover?

### Answers

1. The factory's `RunPolicy`: has the readiness agent judge the requirements, waits for answers while they need clarification, then runs the design steps and traceability.
2. `next`.
3. `withoutRequirementsTheRunEscalates` in [factory-core/src/test/java/com/davidparry/factory/domain/run/ReadinessThenDesignTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/ReadinessThenDesignTest.java) is the first test of `ReadinessThenDesign`. It exercises the behavior named by that method: without requirements the run escalates. Other tests in that file: `theJudgeIsGivenTheRequirementsOnTheBoard`, `aReadyVerdictHandsTheRequirementsToDesign`, `aReadyVerdictThenRunsRisksTheTaskPlanAndTraceability`, `aVerdictWithoutAStatusEscalates`.
