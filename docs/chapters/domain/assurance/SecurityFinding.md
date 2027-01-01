# SecurityFinding

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityFinding.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityFinding.java).

## The type

One security weakness.

Public surface:

- `SecurityFinding(String area, String severity, String title, String evidence, String remediation, String subject)`
- `Severity level()`
- `boolean critical()`
- `String line()`

## Training

1. What is `SecurityFinding` responsible for?
2. Which methods does `SecurityFinding` expose?
3. Which project types use `SecurityFinding`?

### Answers

1. One security weakness.
2. `level`, `critical`, `line`.
3. [Assurance](../../adapter/assurance/Assurance.md), [AssuredRoute](../../adapter/graph/AssuredRoute.md), [CheckoutSecurity](../../adapter/agent/CheckoutSecurity.md), [OptionNames](../../adapter/graph/OptionNames.md), [ProjectCalls](../../adapter/readiness/ProjectCalls.md), [SecurityBrief](SecurityBrief.md), [SecurityEvidence](SecurityEvidence.md), [SecurityRating](SecurityRating.md) and 3 more.
