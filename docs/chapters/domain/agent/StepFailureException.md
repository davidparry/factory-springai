# StepFailureException

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/StepFailureException.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/StepFailureException.java).

## The type

Carries a classified `StepFailure` out of an agent call. The message is the failure's kind and reason, with its sanitised detail in brackets, and never quotes the prompt or the model's output.

Public surface:

- `StepFailureException(StepFailure failure)`
- `StepFailureException(StepFailure failure, Throwable cause)`
- `StepFailure failure()`

## Training

1. What is `StepFailureException` responsible for?
2. Which methods does `StepFailureException` expose?
3. What does the test `theExceptionMessageIsTheKindReasonAndDetail` cover?

### Answers

1. Carries a classified `StepFailure` out of an agent call.
2. `failure`.
3. `theExceptionMessageIsTheKindReasonAndDetail` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/StepFailureTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/StepFailureTest.java): A `StepFailureException`'s message is the failure's kind and reason, with the detail in brackets when there is one.
