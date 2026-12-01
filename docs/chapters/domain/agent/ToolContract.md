# ToolContract

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/ToolContract.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/ToolContract.java).

## The type

How many times each of an agent's tools must actually run before the attempt's reply is accepted. An empty contract asks for nothing.

Public surface:

- `ToolContract(Map<ToolId, Integer> minimums)`
- `static ToolContract none()`
- `boolean isEmpty()`
- `ToolContract checkedAgainst(List<ToolId> tools)`: Fails when a minimum names a tool this agent does not have.
- `List<Shortfall> unmet(Map<ToolId, Integer> counts)`: Tools called fewer times than required, in the contract's order.

Nested record `ToolContract.Shortfall`: One tool that ran fewer times than its minimum.

- `Shortfall(ToolId tool, int actual, int required)`
- `String detail()`

## Training

1. What is `ToolContract` responsible for?
2. Which methods does `ToolContract` expose?
3. What does the test `noneIsNeverUnmet` cover?

### Answers

1. How many times each of an agent's tools must actually run before the attempt's reply is accepted.
2. `none`, `isEmpty`, `checkedAgainst`, `unmet`.
3. `noneIsNeverUnmet` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/ToolContractTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ToolContractTest.java) is the first test of `ToolContract`. It exercises the behavior named by that method: none is never unmet. Other tests in that file: `aToolAtItsMinimumIsClearAndEachShortToolIsNamed`, `zeroAndNegativeMinimumsAreRejected`, `aMinimumForAToolOutsideTheSpecIsRejected`.
