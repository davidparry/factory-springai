# RiskTier

Package `com.davidparry.factory.domain.run`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/run/RiskTier.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/run/RiskTier.java).

## The type

How much care a run's work calls for. Every tier may run, and no tier adds an approval step, though the factory's tools are not read-only: the factory writes the checkout's requirements catalog through the spec server, and a client's build runs in a hardened container unless the sandbox is the host.

Public surface:

- `LOW("low")`
- `MEDIUM("medium")`
- `HIGH("high")`
- `String code()`: The tier as an API and a board reader spell it, such as `low`.
- `static Optional<RiskTier> parse(String raw)`: The tier `raw` spells, in any letter case, or empty when it spells none.
- `String toString()`

## Training

1. What is `RiskTier` responsible for?
2. Which methods does `RiskTier` expose?
3. What does the test `aTierIsReadFromItsCodeOrItsName` cover?

### Answers

1. How much care a run's work calls for.
2. `code`, `parse`, `toString`.
3. `aTierIsReadFromItsCodeOrItsName` in [factory-core/src/test/java/com/davidparry/factory/domain/run/RiskTierTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/run/RiskTierTest.java) is the first test of `RiskTier`. It exercises the behavior named by that method: a tier is read from its code or its name.
