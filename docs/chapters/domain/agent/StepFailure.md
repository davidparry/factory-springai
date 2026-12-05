# StepFailure

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/StepFailure.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/StepFailure.java).

## The type

Why one attempt at a step failed, classified by what a retry can do about it.

Public surface:

- `String reason()`: A `ReasonCode`'s code, or `http-<status>`.
- `String detail()`: A sanitised explanation, never prompt or completion text; empty when there is none.
- `default boolean is(ReasonCode code)`: Whether this failure's reason is `code`.
- `default String kind()`: `transient`, `conflict`, `semantic` or `fatal`.
- `static StepFailure of(String kind, String reason, String detail)`: Rebuilds a failure from a stored `kind()`; an unknown kind reads as fatal.

Nested record `StepFailure.Transient`: The provider or the network failed; the same request may succeed after a pause.

- `Transient(String reason, String detail)`
- `Transient(ReasonCode reason, String detail)`

Nested record `StepFailure.Conflict`: Someone wrote to the board while the step ran; rerunning on the new board can succeed at once.

- `Conflict(String reason, String detail)`
- `Conflict(ReasonCode reason, String detail)`

Nested record `StepFailure.Semantic`: The model answered, but not usably; a retry with a note about what went wrong may fix it.

- `Semantic(String reason, String detail)`
- `Semantic(ReasonCode reason, String detail)`

Nested record `StepFailure.Fatal`: Retrying cannot help: bad credentials, a refused request, a prompt that cannot fit.

- `Fatal(String reason, String detail)`
- `Fatal(ReasonCode reason, String detail)`

Implemented by [StepFailure.Conflict](StepFailure.md), [StepFailure.Fatal](StepFailure.md), [StepFailure.Semantic](StepFailure.md) and [StepFailure.Transient](StepFailure.md).

## Training

1. What is `StepFailure` responsible for?
2. Which methods does `StepFailure` expose?
3. What does the test `eachClassNamesItsKind` cover?

### Answers

1. Why one attempt at a step failed, classified by what a retry can do about it.
2. `reason`, `detail`, `is`, `kind`, `of`.
3. `eachClassNamesItsKind` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/StepFailureTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/StepFailureTest.java): Each `StepFailure` class reports its own kind: `transient`, `conflict`, `semantic` or `fatal`. Other tests in that file: `theExceptionMessageIsTheKindReasonAndDetail`, `aFailureNeedsAReason`, `aFailureWithoutDetailHasAnEmptyOne`, `aStoredKindIsReadBackAsItsClassAndAnUnknownOneAsFatal`.
