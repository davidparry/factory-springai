# SecurityScanner

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityScanner.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/SecurityScanner.java).

## The type

Gathers the deterministic security evidence of one repository, named by a path or a URL.

Annotations: `@FunctionalInterface`.

Public surface:

- `SecurityEvidence scan(String repository)`

Implemented by [ConfinedSecurityScanner](../../adapter/assurance/ConfinedSecurityScanner.md).

## Training

1. What is `SecurityScanner` responsible for?
2. Which methods does `SecurityScanner` expose?
3. Which classes implement `SecurityScanner`?

### Answers

1. Gathers the deterministic security evidence of one repository, named by a path or a URL.
2. `scan`.
3. `ConfinedSecurityScanner`.
