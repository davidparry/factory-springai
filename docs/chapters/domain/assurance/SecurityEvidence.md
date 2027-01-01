# SecurityEvidence

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityEvidence.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityEvidence.java).

## The type

What code found about a repository's security before any model read it.

Public surface:

- `SecurityEvidence(String summary, List<SecurityFinding> findings)`
- `SecurityEvidence NONE = new SecurityEvidence("", List.of())`

## Training

1. What is `SecurityEvidence` responsible for?
2. How is a `SecurityEvidence` constructed?
3. Which project types use `SecurityEvidence`?

### Answers

1. What code found about a repository's security before any model read it.
2. `SecurityEvidence(String summary, List<SecurityFinding> findings)`
3. [Assurance](../../adapter/assurance/Assurance.md), [AssuranceSteps](../../adapter/graph/AssuranceSteps.md), [CheckoutSecurity](../../adapter/agent/CheckoutSecurity.md), [CheckoutSessions](../../adapter/agent/CheckoutSessions.md), [ConfinedSecurityScanner](../../adapter/assurance/ConfinedSecurityScanner.md), [ProjectCalls](../../adapter/readiness/ProjectCalls.md), [SecurityScanner](SecurityScanner.md) and [SessionRepositories](../readiness/SessionRepositories.md).
