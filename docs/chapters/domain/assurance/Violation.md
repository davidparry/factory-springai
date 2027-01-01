# Violation

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/Violation.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/Violation.java).

## The type

A runtime check that failed.

Public surface:

- `Violation(String kind, String severity, String step, String detail)`
- `String PRECONDITION = "precondition"`
- `String POSTCONDITION = "postcondition"`
- `String TRANSITION = "transition"`
- `String TOOL_RESULT = "tool-result"`
- `String SIDE_EFFECT = "side-effect"`

## Training

1. What is `Violation` responsible for?
2. How is a `Violation` constructed?
3. Which project types use `Violation`?

### Answers

1. A runtime check that failed.
2. `Violation(String kind, String severity, String step, String detail)`
3. [Assurance](../../adapter/assurance/Assurance.md), [AssuranceBoard](../../adapter/assurance/AssuranceBoard.md), [AssuranceListener](../../adapter/assurance/AssuranceListener.md), [JudgeGate](../../adapter/assurance/JudgeGate.md), [Lessons](../../adapter/assurance/Lessons.md), [NodeCheck](../../adapter/graph/NodeCheck.md) and [PassInterceptors](../../adapter/graph/PassInterceptors.md).
