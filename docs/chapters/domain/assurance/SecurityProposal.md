# SecurityProposal

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityProposal.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityProposal.java).

## The type

A fix the security review proposes for one finding.

Public surface:

- `SecurityProposal(String finding, String severity, String fix, String requirement)`
- `boolean critical()`: Whether this proposal answers a critical finding.

## Training

1. What is `SecurityProposal` responsible for?
2. Which methods does `SecurityProposal` expose?
3. Which project types use `SecurityProposal`?

### Answers

1. A fix the security review proposes for one finding.
2. `critical`.
3. [RouteRules](../route/RouteRules.md) and [SecurityReview](SecurityReview.md).
