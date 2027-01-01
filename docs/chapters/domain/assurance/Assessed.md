# Assessed

Package `com.davidparry.factory.domain.assurance`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/assurance/Assessed.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/assurance/Assessed.java).

## The type

A review that may carry the scores behind its verdict.

Public surface:

- `Assessment assessment()`: The scores, or null when the reviewer gave none.
- `T heldTo(int threshold)`: This review held to `threshold`: the scores carry it, and an approval whose scores fall short becomes a request for changes.

Implemented by [ArchitectureReview](../testing/ArchitectureReview.md), [DeliveryReview](../delivery/DeliveryReview.md) and [DesignReview](../design/DesignReview.md).

## Training

1. What is `Assessed` responsible for?
2. Which methods does `Assessed` expose?
3. Which classes implement `Assessed`?

### Answers

1. A review that may carry the scores behind its verdict.
2. `assessment`, `heldTo`.
3. `ArchitectureReview`, `DeliveryReview`, `DesignReview`.
