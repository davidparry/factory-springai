# Validity

Package `com.davidparry.factory.domain.longterm`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/longterm/Validity.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/longterm/Validity.java).

## The type

When a proposition held: from when it was stated until it was superseded, revoked or contradicted.

Public surface:

- `Validity(Instant from, Instant to)`
- `static Validity since(Instant from)`
- `Validity closedAt(Instant at)`: Closed at `at`, never before it started; a closed validity stays as it was.

## Training

1. What is `Validity` responsible for?
2. Which methods does `Validity` expose?
3. What does the test `aValidityClosesOnceAndNeverBeforeItStarted` cover?

### Answers

1. When a proposition held: from when it was stated until it was superseded, revoked or contradicted.
2. `since`, `closedAt`.
3. `aValidityClosesOnceAndNeverBeforeItStarted` in [factory-core/src/test/java/com/davidparry/factory/domain/longterm/ValidityTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/longterm/ValidityTest.java) is the first test of `Validity`. It exercises the behavior named by that method: a validity closes once and never before it started. Other tests in that file: `aValidityNeedsAStartAndCannotEndBeforeIt`.
