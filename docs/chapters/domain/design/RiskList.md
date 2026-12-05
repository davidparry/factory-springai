# RiskList

Package `com.davidparry.factory.domain.design`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/design/RiskList.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/design/RiskList.java).

## The type

Structured output of the design-risks agent: the risks the requirements imply, one string each.

Public surface:

- `RiskList(List<String> risks)`

## Training

1. What is `RiskList` responsible for?
2. How is a `RiskList` constructed?
3. What does the test `aListWithoutRisksIsEmpty` cover?

### Answers

1. Structured output of the design-risks agent: the risks the requirements imply, one string each.
2. `RiskList(List<String> risks)`
3. `aListWithoutRisksIsEmpty` in [factory-core/src/test/java/com/davidparry/factory/domain/design/RiskListTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/design/RiskListTest.java) is the first test of `RiskList`. It exercises the behavior named by that method: a list without risks is empty.
