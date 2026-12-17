# ToolContract

Package `com.davidparry.factory.domain.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/domain/agent/ToolContract.java](../../../../factory-core/src/main/java/com/davidparry/factory/domain/agent/ToolContract.java).

## The type

How many times each of an agent's tools must actually run before the attempt's reply is accepted, and how many times each may run in one model call before the next call of it is refused. An empty contract asks for nothing and limits nothing.

Public surface:

- `ToolContract(Map<ToolId, Integer> minimums, Map<ToolId, Integer> maximums)`
- `CheckId CHECK = new CheckId("tool-contract")`: The check a pack with a contract that is not empty has bound, by the id a rule names it with.
- `ToolContract(Map<ToolId, Integer> minimums)`: A contract of minimums alone.
- `static ToolContract none()`
- `boolean isEmpty()`
- `int maximum(ToolId tool)`: How many times `tool` may run in one model call, or 0 when it has no limit.
- `ToolContract checkedAgainst(List<ToolId> tools)`: Fails when a minimum or a maximum names a tool this agent does not have.
- `List<Shortfall> unmet(Map<ToolId, Integer> counts)`: Tools called fewer times than required, in the contract's order.

Nested record `ToolContract.Shortfall`: One tool that ran fewer times than its minimum.

- `Shortfall(ToolId tool, int actual, int required)`
- `String detail()`

## Training

1. What is `ToolContract` responsible for?
2. Which methods does `ToolContract` expose?
3. What does the test `noneIsNeverUnmet` cover?

### Answers

1. How many times each of an agent's tools must actually run before the attempt's reply is accepted, and how many times each may run in one model call before the next call of it is refused.
2. `none`, `isEmpty`, `maximum`, `checkedAgainst`, `unmet`.
3. `noneIsNeverUnmet` in [factory-core/src/test/java/com/davidparry/factory/domain/agent/ToolContractTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/domain/agent/ToolContractTest.java) is the first test of `ToolContract`. It exercises the behavior named by that method: none is never unmet. Other tests in that file: `aMaximumCapsItsToolAloneAndAsksForNoCalls`, `aToolMayNeedAsManyCallsAsItAllowsButNoMore`, `zeroAndMissingMaximumsAreRejected`, `aMaximumForAToolOutsideTheSpecIsRejected`, `aToolAtItsMinimumIsClearAndEachShortToolIsNamed`, `zeroAndNegativeMinimumsAreRejected`, `aMinimumForAToolOutsideTheSpecIsRejected`.
