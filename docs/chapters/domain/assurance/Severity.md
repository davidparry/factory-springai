# Severity

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/Severity.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/Severity.java).

## The type

How much a finding matters, and the points it takes off a security rating.

Public surface:

- `CRITICAL(40)`
- `HIGH(20)`
- `MEDIUM(8)`
- `LOW(3)`
- `INFO(0)`
- `int weight()`: The points one open finding of this severity takes off a rating.
- `static Severity of(String text)`: The severity `text` names in any case; one that names none is medium, so it is never dropped.
- `String code()`

## Training

1. What is `Severity` responsible for?
2. Which methods does `Severity` expose?
3. Which project types use `Severity`?

### Answers

1. How much a finding matters, and the points it takes off a security rating.
2. `weight`, `of`, `code`.
3. [Finding](../improvement/Finding.md), [JudgeGate](../../adapter/assurance/JudgeGate.md), [Lessons](../../adapter/assurance/Lessons.md), [NodeCheck](../../adapter/graph/NodeCheck.md), [SecurityFinding](SecurityFinding.md) and [SecurityProposal](SecurityProposal.md).
